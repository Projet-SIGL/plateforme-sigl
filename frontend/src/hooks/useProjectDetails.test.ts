import { describe, expect, it } from 'vitest';
import { projectDetailsPath } from './useProjectDetails';

describe('projectDetailsPath', () => {
  it('targets the Projets service under the gateway prefix', () => {
    expect(projectDetailsPath('42')).toBe('/projets/42');
  });

  it('encodes the id so that it cannot change the path', () => {
    expect(projectDetailsPath('../apprentis')).toBe('/projets/..%2Fapprentis');
  });
});
