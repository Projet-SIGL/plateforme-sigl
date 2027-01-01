import { useMutation, useQuery, useQueryClient } from '@tanstack/react-query';
import type { NotificationPreferences } from '../types/notificationPreferences';
import { useApiClient } from './useApiClient';

/** Relative to `VITE_API_BASE_URL`, which already ends with the gateway's `/api` prefix. */
const PREFERENCES_PATH = '/notifications/preferences';
const PREFERENCES_KEY = ['notifications', 'preferences'];

/** Preferences of the signed-in user: the service reads the user from the token. */
export function useNotificationPreferences() {
  const request = useApiClient();
  return useQuery({
    queryKey: PREFERENCES_KEY,
    queryFn: () => request<NotificationPreferences>(PREFERENCES_PATH),
  });
}

export function useSaveNotificationPreferences() {
  const request = useApiClient();
  const queryClient = useQueryClient();
  return useMutation({
    mutationFn: (body: NotificationPreferences) =>
      request<NotificationPreferences>(PREFERENCES_PATH, { method: 'PUT', body: JSON.stringify(body) }),
    onSuccess: (saved) => queryClient.setQueryData(PREFERENCES_KEY, saved),
  });
}
