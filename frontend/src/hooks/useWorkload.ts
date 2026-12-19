import { useQuery } from '@tanstack/react-query';
import type { Period, Workload } from '../types/dashboard';
import { useApiClient } from './useApiClient';

/** Relative to `VITE_API_BASE_URL`, which already ends with the gateway's `/api` prefix. */
export function workloadPath({ from, to }: Period): string {
  return `/projets/charge?debut=${encodeURIComponent(from)}&fin=${encodeURIComponent(to)}`;
}

/** Workload of the apprentices and of the teams of visible projects (story L05, rule R8). */
export function useWorkload(period: Period) {
  const request = useApiClient();
  return useQuery({
    queryKey: ['projets', 'charge', period.from, period.to],
    queryFn: () => request<Workload>(workloadPath(period)),
  });
}
