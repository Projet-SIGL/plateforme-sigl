import { describe, expect, it } from 'vitest';
import type { EmployeeName } from '../types/employee';
import { compareByName, employeeNamesPath } from './useEmployeeNames';

describe('employeeNamesPath', () => {
  it('targets the Apprentis service under the gateway prefix with comma-separated ids', () => {
    expect(employeeNamesPath(['a', 'b'])).toBe('/employes?userIds=a,b');
  });

  it('encodes each id so that it cannot add a parameter', () => {
    expect(employeeNamesPath(['a&admin=1'])).toBe('/employes?userIds=a%26admin%3D1');
  });
});

describe('compareByName', () => {
  const name = (firstName: string | null, lastName: string | null): EmployeeName => ({
    userId: `${firstName}-${lastName}`,
    firstName,
    lastName,
  });

  it('sorts by last name, then first name, in French order, accounts without a name last', () => {
    const names = [name('Zoé', 'Durand'), name(null, null), name('Émile', 'Écuyer'), name('Adèle', 'Durand')];
    expect(names.sort(compareByName).map((n) => n.firstName)).toEqual(['Adèle', 'Zoé', 'Émile', null]);
  });
});
