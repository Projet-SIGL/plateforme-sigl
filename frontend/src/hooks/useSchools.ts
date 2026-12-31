import { keepPreviousData, useMutation, useQuery, useQueryClient } from '@tanstack/react-query';
import { ApiError } from '../services/api/apiClient';
import type { NewSchool, School } from '../types/school';
import { useApiClient } from './useApiClient';
import { useDebouncedValue } from './useDebouncedValue';

/** Pause in typing before the search is sent, to avoid one request per key stroke. */
export const SEARCH_DELAY_MS = 300;

/** Relative to `VITE_API_BASE_URL`, which already ends with the gateway's `/api` prefix. */
export function schoolsPath(search: string): string {
  const text = search.trim();
  return text === '' ? '/ecoles' : `/ecoles?recherche=${encodeURIComponent(text)}`;
}

/** Schools whose name contains the text, in alphabetical order (story R02, HR). */
export function useSchools(search: string) {
  const request = useApiClient();
  const text = useDebouncedValue(search.trim(), SEARCH_DELAY_MS);
  return useQuery({
    queryKey: ['ecoles', text],
    queryFn: () => request<School[]>(schoolsPath(text)),
    // Keeps the previous options on screen while the user types.
    placeholderData: keepPreviousData,
  });
}

export function useCreateSchool() {
  const request = useApiClient();
  const queryClient = useQueryClient();
  return useMutation({
    mutationFn: (school: NewSchool) =>
      request<School>('/ecoles', { method: 'POST', body: JSON.stringify(school) }),
    onSuccess: () => queryClient.invalidateQueries({ queryKey: ['ecoles'] }),
  });
}

/** On a 409 the service names the school that already has this name, so it can be selected. */
export function existingSchoolOf(error: unknown): School | undefined {
  if (!(error instanceof ApiError) || error.status !== 409) {
    return undefined;
  }
  const body = error.body as { existingSchool?: School } | undefined;
  return body?.existingSchool;
}
