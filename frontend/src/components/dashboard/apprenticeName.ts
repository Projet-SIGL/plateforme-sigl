import type { UseQueryResult } from '@tanstack/react-query';
import type { EmployeeName } from '../../types/employee';
import { formatEmployeeName } from '../project/formatEmployeeName';

/** Name of an apprentice from a lookup already made by the page, or a neutral label. */
export function apprenticeName(names: UseQueryResult<EmployeeName[]>, apprenticeId: string): string {
  const found = names.data?.find((name) => name.userId === apprenticeId);
  return found ? formatEmployeeName(found) : 'Apprenti';
}
