import { describe, expect, it } from 'vitest';
import { labelsError, MAX_LABELS, normalizeLabels, sameLabels } from './profileLabels';

describe('normalizeLabels', () => {
  it('trims labels and drops empty ones', () => {
    expect(normalizeLabels(['  Java ', '', '   '])).toEqual(['Java']);
  });

  it('keeps the first spelling of a label repeated with another case', () => {
    expect(normalizeLabels(['React', 'react', 'REACT', 'Docker'])).toEqual(['React', 'Docker']);
  });
});

describe('labelsError', () => {
  it('accepts a list within the limits', () => {
    expect(labelsError(['Java', 'x'.repeat(100)])).toBeUndefined();
  });

  it('refuses a label longer than 100 characters', () => {
    expect(labelsError(['x'.repeat(101)])).toMatch(/100 caractères/);
  });

  it('refuses more than 30 labels', () => {
    const labels = Array.from({ length: MAX_LABELS + 1 }, (_, index) => `skill ${index}`);
    expect(labelsError(labels)).toBe('30 éléments au maximum.');
  });
});

describe('sameLabels', () => {
  it('compares order as well as content', () => {
    expect(sameLabels(['a', 'b'], ['a', 'b'])).toBe(true);
    expect(sameLabels(['a', 'b'], ['b', 'a'])).toBe(false);
    expect(sameLabels(['a'], ['a', 'b'])).toBe(false);
  });
});
