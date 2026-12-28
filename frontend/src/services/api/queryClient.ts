import { MutationCache, QueryCache, QueryClient } from '@tanstack/react-query';
import { SessionExpiredError } from '../auth/SessionExpiredError';
import { ApiError } from './apiClient';

const MAX_RETRIES = 3;

/**
 * Client errors (401, 403, 404, 409...) and an expired session do not change on retry;
 * server errors such as 503 and network failures may.
 */
export function shouldRetry(failureCount: number, error: unknown): boolean {
  if (error instanceof SessionExpiredError) {
    return false;
  }
  if (error instanceof ApiError && error.status < 500) {
    return false;
  }
  return failureCount < MAX_RETRIES;
}

/**
 * @param onUnauthorized called once when the gateway answers 401 (token revoked, realm
 *   restarted): the session is no longer valid, so the user must log in again.
 */
export function createQueryClient(onUnauthorized: () => void): QueryClient {
  // Several queries usually fail together; one redirect to the login page is enough.
  let loginRequested = false;
  const handleError = (error: unknown) => {
    if (error instanceof ApiError && error.status === 401 && !loginRequested) {
      loginRequested = true;
      onUnauthorized();
    }
  };

  return new QueryClient({
    queryCache: new QueryCache({ onError: handleError }),
    mutationCache: new MutationCache({ onError: handleError }),
    defaultOptions: {
      queries: { retry: shouldRetry },
    },
  });
}
