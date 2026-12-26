import { useMutation, useQuery, useQueryClient } from '@tanstack/react-query';
import type { ApprenticeProfile, ApprenticeProfileChange, ApprenticeSummary } from '../types/apprentice';
import { useApiClient } from './useApiClient';

/** Relative to `VITE_API_BASE_URL`, which already ends with the gateway's `/api` prefix. */
export function apprenticeProfilePath(apprenticeId: string): string {
  return `/apprentis/${encodeURIComponent(apprenticeId)}/profil`;
}

function profileKey(apprenticeId: string) {
  return ['apprentis', apprenticeId, 'profil'] as const;
}

/** The apprentice file of the signed-in apprentice, to reach their own page. */
export function useMyApprentice(enabled = true) {
  const request = useApiClient();
  return useQuery({
    queryKey: ['apprentis', 'moi'],
    queryFn: () => request<ApprenticeSummary>('/apprentis/moi'),
    enabled,
  });
}

/** The service answers 403 unless the apprentice reads their own profile. */
export function useApprenticeProfile(apprenticeId: string) {
  const request = useApiClient();
  return useQuery({
    queryKey: profileKey(apprenticeId),
    queryFn: () => request<ApprenticeProfile>(apprenticeProfilePath(apprenticeId)),
  });
}

export function useUpdateApprenticeProfile(apprenticeId: string) {
  const request = useApiClient();
  const queryClient = useQueryClient();
  return useMutation({
    mutationFn: (change: ApprenticeProfileChange) =>
      request<ApprenticeProfile>(apprenticeProfilePath(apprenticeId), {
        method: 'PATCH',
        body: JSON.stringify(change),
      }),
    // The answer is the saved profile, cleaned by the service: show that instead of refetching.
    onSuccess: (profile) => queryClient.setQueryData(profileKey(apprenticeId), profile),
  });
}
