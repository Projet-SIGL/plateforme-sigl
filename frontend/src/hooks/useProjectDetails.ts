import { useQuery } from '@tanstack/react-query';
import type { ProjectDetails } from '../types/project';
import { useApiClient } from './useApiClient';

/** Relative to `VITE_API_BASE_URL`, which already ends with the gateway's `/api` prefix. */
export function projectDetailsPath(projectId: string): string {
  return `/projets/${encodeURIComponent(projectId)}`;
}

/**
 * Project page data (story P04). The Projets service applies rules R7 and R8 and answers 403
 * for a hidden project as well as for an unknown id, so the caller cannot tell them apart.
 */
export function useProjectDetails(projectId: string) {
  const request = useApiClient();
  return useQuery({
    queryKey: ['projets', projectId],
    queryFn: () => request<ProjectDetails>(projectDetailsPath(projectId)),
  });
}
