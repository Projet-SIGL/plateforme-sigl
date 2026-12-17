import type { EmployeeName } from '../../types/employee';

/** "First Last", or a neutral label for an account that has no name. */
export function formatEmployeeName(name: EmployeeName): string {
  const fullName = [name.firstName, name.lastName].filter(Boolean).join(' ');
  return fullName || 'Nom non renseigné';
}
