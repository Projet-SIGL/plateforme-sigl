import { describe, expect, it } from 'vitest';
import { apprenticeCalendarPath, apprenticeFilePath } from './useApprenticeFile';

describe('apprentice file paths', () => {
  it('target the Apprentis service under the gateway prefix', () => {
    expect(apprenticeFilePath('42')).toBe('/apprentis/42');
    expect(apprenticeCalendarPath('42')).toBe('/apprentis/42/calendrier');
  });

  it('encode the id so that it cannot change the path', () => {
    expect(apprenticeFilePath('../ecoles')).toBe('/apprentis/..%2Fecoles');
  });
});
