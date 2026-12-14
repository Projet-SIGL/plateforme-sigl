import { keepPreviousData, useQuery } from '@tanstack/react-query';
import type { CalendarPeriod, DateRange } from '../types/calendar';
import { useApiClient } from './useApiClient';

export function schedulePath(apprenticeId: string, range: DateRange): string {
  const params = new URLSearchParams({ debut: range.from, fin: range.to });
  return `/api/apprentis/${encodeURIComponent(apprenticeId)}/calendrier?${params.toString()}`;
}

/** Calendar periods of an apprentice that overlap the range; idle until both are known. */
export function useSchedule(apprenticeId: string | undefined, range: DateRange | undefined) {
  const request = useApiClient();
  return useQuery({
    queryKey: ['apprentis', apprenticeId, 'calendrier', range],
    queryFn: () => request<CalendarPeriod[]>(schedulePath(apprenticeId ?? '', range as DateRange)),
    enabled: apprenticeId !== undefined && range !== undefined,
    // Keeps the previous week on screen while the next one loads, instead of an empty grid.
    placeholderData: keepPreviousData,
  });
}
