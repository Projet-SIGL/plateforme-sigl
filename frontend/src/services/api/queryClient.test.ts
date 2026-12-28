import { MutationObserver } from '@tanstack/react-query';
import { describe, expect, it, vi } from 'vitest';
import { SessionExpiredError } from '../auth/SessionExpiredError';
import { ApiError } from './apiClient';
import { createQueryClient, shouldRetry } from './queryClient';

function failWith(status: number) {
  return async () => {
    throw new ApiError(status, `failed with ${status}`);
  };
}

describe('shouldRetry', () => {
  it('never retries client errors such as an expired session or a denied access', () => {
    expect(shouldRetry(0, new ApiError(401, 'unauthorized'))).toBe(false);
    expect(shouldRetry(0, new ApiError(403, 'forbidden'))).toBe(false);
  });

  it('never retries an expired session: the user is already sent to the login page', () => {
    expect(shouldRetry(0, new SessionExpiredError(new Error('refresh failed')))).toBe(false);
  });

  it('retries server errors and network failures up to three times', () => {
    expect(shouldRetry(0, new ApiError(503, 'unavailable'))).toBe(true);
    expect(shouldRetry(2, new TypeError('Failed to fetch'))).toBe(true);
    expect(shouldRetry(3, new ApiError(503, 'unavailable'))).toBe(false);
  });

  it('is the default retry policy of the query client', () => {
    expect(createQueryClient(vi.fn()).getDefaultOptions().queries?.retry).toBe(shouldRetry);
  });
});

describe('createQueryClient', () => {
  it('asks for a new login once when several queries get a 401 from the gateway', async () => {
    const onUnauthorized = vi.fn();
    const queryClient = createQueryClient(onUnauthorized);

    await Promise.allSettled([
      queryClient.fetchQuery({ queryKey: ['projects'], queryFn: failWith(401) }),
      queryClient.fetchQuery({ queryKey: ['meetings'], queryFn: failWith(401) }),
    ]);

    expect(onUnauthorized).toHaveBeenCalledTimes(1);
  });

  it('asks for a new login when a mutation gets a 401', async () => {
    const onUnauthorized = vi.fn();
    const queryClient = createQueryClient(onUnauthorized);

    await new MutationObserver(queryClient, { mutationFn: failWith(401) }).mutate().catch(() => undefined);

    expect(onUnauthorized).toHaveBeenCalledTimes(1);
  });

  it('leaves other errors to the page, e.g. a 403', async () => {
    const onUnauthorized = vi.fn();
    const queryClient = createQueryClient(onUnauthorized);

    await queryClient.fetchQuery({ queryKey: ['projects'], queryFn: failWith(403) }).catch(() => undefined);

    expect(onUnauthorized).not.toHaveBeenCalled();
  });
});
