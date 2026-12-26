import type { UseQueryResult } from '@tanstack/react-query';
import type { EmployeeName } from '../../types/employee';
import { formatEmployeeName } from '../project/formatEmployeeName';

/** Name of a person from a lookup already made by the page, or a neutral label. */
export function apprenticeName(
  names: UseQueryResult<EmployeeName[]>,
  userId: string,
  fallback = 'Apprenti',
): string {
  const found = names.data?.find((name) => name.userId === userId);
  return found ? formatEmployeeName(found) : fallback;
}
