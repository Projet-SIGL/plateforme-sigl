import { describe, expect, it } from 'vitest';
import { formatLocalDate } from './formatLocalDate';

describe('formatLocalDate', () => {
  it('keeps the calendar day whatever the time zone', () => {
    expect(formatLocalDate('2027-01-01')).toBe('1 janvier 2027');
    expect(formatLocalDate('2027-12-31')).toBe('31 décembre 2027');
  });
});
