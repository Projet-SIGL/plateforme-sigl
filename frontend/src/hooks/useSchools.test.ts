import { describe, expect, it } from 'vitest';
import { ApiError } from '../services/api/apiClient';
import { existingSchoolOf, schoolsPath } from './useSchools';

describe('schoolsPath', () => {
  it('lists every school without search text', () => {
    expect(schoolsPath('  ')).toBe('/ecoles');
  });

  it('encodes the search text', () => {
    expect(schoolsPath(' IUT & co ')).toBe('/ecoles?recherche=IUT%20%26%20co');
  });
});

describe('existingSchoolOf', () => {
  const school = { id: 's', name: 'ESEO', address: 'Angers' };

  it('reads the school named by a 409', () => {
    expect(existingSchoolOf(new ApiError(409, 'conflict', { existingSchool: school }))).toEqual(school);
  });

  it('ignores other errors', () => {
    expect(existingSchoolOf(new ApiError(400, 'bad', { existingSchool: school }))).toBeUndefined();
    expect(existingSchoolOf(new Error('network'))).toBeUndefined();
    expect(existingSchoolOf(new ApiError(409, 'conflict'))).toBeUndefined();
  });
});
