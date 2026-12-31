import { describe, expect, it } from 'vitest';
import { apprenticeProfilePath } from './useApprenticeProfile';

describe('apprenticeProfilePath', () => {
  it('targets the Apprentis service under the gateway prefix', () => {
    expect(apprenticeProfilePath('42')).toBe('/apprentis/42/profil');
  });

  it('encodes the id so that it cannot change the path', () => {
    expect(apprenticeProfilePath('../ecoles')).toBe('/apprentis/..%2Fecoles/profil');
  });
});
