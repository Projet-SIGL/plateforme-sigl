import { useQuery } from '@tanstack/react-query';
import type { TeamGantt } from '../types/gantt';
import { useApiClient } from './useApiClient';

/** Relative to `VITE_API_BASE_URL`, which already ends with the gateway's `/api` prefix. */
export function teamGanttPath(projectId: string): string {
  return `/projets/${encodeURIComponent(projectId)}/charge`;
}

/** Story C15: only the manager of the project gets it; the service answers 403 to others. */
export function useTeamGantt(projectId: string) {
  const request = useApiClient();
  return useQuery({
    queryKey: ['projets', projectId, 'charge'],
    queryFn: () => request<TeamGantt>(teamGanttPath(projectId)),
  });
}
