import { useQuery } from '@tanstack/react-query';
import type { EmployeeName } from '../types/employee';
import { useApiClient } from './useApiClient';

/** Upper bound of one request, set by the Apprentis service. */
export const MAX_USER_IDS_PER_REQUEST = 50;

/** Names change rarely; a page that shows the same people again does not need a new call. */
const NAMES_STALE_TIME_MS = 5 * 60 * 1000;

/** Relative to `VITE_API_BASE_URL`, which already ends with the gateway's `/api` prefix. */
export function employeeNamesPath(userIds: readonly string[]): string {
  return `/employes?userIds=${userIds.map(encodeURIComponent).join(',')}`;
}

function inBatches<T>(items: readonly T[], size: number): T[][] {
  const batches: T[][] = [];
  for (let start = 0; start < items.length; start += size) {
    batches.push(items.slice(start, start + size));
  }
  return batches;
}

/**
 * Names of the given accounts, sorted by last name then first name. Unknown ids are absent
 * from the result. Nothing is requested for an empty list.
 */
export function useEmployeeNames(userIds: readonly string[]) {
  const request = useApiClient();
  // Sorted so that the same set of ids shares one cache entry whatever its order.
  const ids = [...new Set(userIds)].sort();
  return useQuery({
    queryKey: ['employes', ids],
    enabled: ids.length > 0,
    staleTime: NAMES_STALE_TIME_MS,
    queryFn: async () => {
      const batches = await Promise.all(
        inBatches(ids, MAX_USER_IDS_PER_REQUEST).map((batch) =>
          request<EmployeeName[]>(employeeNamesPath(batch)),
        ),
      );
      // With a single batch this keeps the service order; several batches are merged by name.
      return batches.length === 1 ? batches[0] : batches.flat().sort(compareByName);
    },
  });
}

const collator = new Intl.Collator('fr', { sensitivity: 'base' });

function compareNullable(a: string | null, b: string | null): number {
  if (a === b) return 0;
  if (a === null) return 1;
  if (b === null) return -1;
  return collator.compare(a, b);
}

/** Same order as the service: last name, then first name, accounts without a name last. */
export function compareByName(a: EmployeeName, b: EmployeeName): number {
  return compareNullable(a.lastName, b.lastName) || compareNullable(a.firstName, b.firstName);
}
