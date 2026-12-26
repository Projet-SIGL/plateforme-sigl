import { useQuery } from '@tanstack/react-query';
import type { ApprenticeFile, ApprenticeSummary, CalendarPeriod } from '../types/apprentice';
import { useApiClient } from './useApiClient';

/** Relative to `VITE_API_BASE_URL`, which already ends with the gateway's `/api` prefix. */
export function apprenticeFilePath(apprenticeId: string): string {
  return `/apprentis/${encodeURIComponent(apprenticeId)}`;
}

export function apprenticeCalendarPath(apprenticeId: string): string {
  return `${apprenticeFilePath(apprenticeId)}/calendrier`;
}

/** A master only gets the apprentices they supervise; the service answers 403 for the others. */
export function useApprenticeFile(apprenticeId: string) {
  const request = useApiClient();
  return useQuery({
    queryKey: ['apprentis', apprenticeId, 'fiche'],
    queryFn: () => request<ApprenticeFile>(apprenticeFilePath(apprenticeId)),
  });
}

/** Every period of the work-study calendar: a contract is short enough to show it whole. */
export function useApprenticeCalendar(apprenticeId: string) {
  const request = useApiClient();
  return useQuery({
    queryKey: ['apprentis', apprenticeId, 'calendrier'],
    queryFn: () => request<CalendarPeriod[]>(apprenticeCalendarPath(apprenticeId)),
  });
}

/** Apprentices still followed (not archived), in name order. */
export function useApprentices(enabled = true) {
  const request = useApiClient();
  return useQuery({
    queryKey: ['apprentis', 'liste'],
    queryFn: () => request<ApprenticeSummary[]>('/apprentis'),
    enabled,
  });
}
