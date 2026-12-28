import { describe, expect, it } from 'vitest';
import { isRole, ROLES } from './role';

describe('isRole', () => {
  it('accepts the eight platform roles', () => {
    expect(ROLES).toHaveLength(8);
    expect(ROLES.every(isRole)).toBe(true);
  });

  it('rejects Keycloak default roles and wrong case', () => {
    expect(isRole('offline_access')).toBe(false);
    expect(isRole('admin')).toBe(false);
  });
});
