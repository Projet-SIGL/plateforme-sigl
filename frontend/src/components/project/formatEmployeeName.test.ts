import { describe, expect, it } from 'vitest';
import { formatEmployeeName } from './formatEmployeeName';

describe('formatEmployeeName', () => {
  it('shows the first name then the last name', () => {
    expect(formatEmployeeName({ userId: 'u', firstName: 'Camille', lastName: 'Chef' })).toBe('Camille Chef');
  });

  it('keeps the part that is known', () => {
    expect(formatEmployeeName({ userId: 'u', firstName: null, lastName: 'Chef' })).toBe('Chef');
  });

  it('never shows the account id of an account without a name', () => {
    expect(formatEmployeeName({ userId: 'u', firstName: null, lastName: null })).toBe('Nom non renseigné');
  });
});
