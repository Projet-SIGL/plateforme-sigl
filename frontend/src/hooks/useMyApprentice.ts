import { useQuery } from '@tanstack/react-query';
import type { Apprentice } from '../types/apprentice';
import { useApiClient } from './useApiClient';

/** The apprentice file of the connected account, which gives the id used by the other routes. */
export function useMyApprentice() {
  const request = useApiClient();
  return useQuery({
    queryKey: ['apprentis', 'moi'],
    queryFn: () => request<Apprentice>('/api/apprentis/moi'),
  });
}
