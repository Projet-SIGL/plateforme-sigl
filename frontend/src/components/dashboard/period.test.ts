import { describe, expect, it } from 'vitest';
import { defaultPeriod, isValidPeriod, isoLocalDate } from './period';

describe('dashboard period', () => {
  it('formats a local date without shifting it to UTC', () => {
    expect(isoLocalDate(new Date(2027, 0, 5))).toBe('2027-01-05');
  });

  it('defaults to the next 90 days', () => {
    expect(defaultPeriod(new Date(2027, 1, 15))).toEqual({ from: '2027-02-15', to: '2027-05-16' });
  });

  it('accepts a period whose end follows or equals its start', () => {
    expect(isValidPeriod({ from: '2027-01-01', to: '2027-01-01' })).toBe(true);
    expect(isValidPeriod({ from: '2027-02-01', to: '2027-01-01' })).toBe(false);
    expect(isValidPeriod({ from: '', to: '2027-01-01' })).toBe(false);
  });
});
