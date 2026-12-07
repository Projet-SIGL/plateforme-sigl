import { useMemo } from 'react';
import { createApiClient, type ApiRequest } from '../services/api/apiClient';
import { requireEnv } from '../services/env';
import { useAuth } from './useAuth';

/** Use the returned function in `queryFn` and `mutationFn`, never `fetch` directly. */
export function useApiClient(): ApiRequest {
  const { getAccessToken } = useAuth();
  return useMemo(() => createApiClient(requireEnv('VITE_API_BASE_URL'), getAccessToken), [getAccessToken]);
}
