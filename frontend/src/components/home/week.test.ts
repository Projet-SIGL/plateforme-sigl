import { describe, expect, it } from 'vitest';
import { addDays, weekOf } from './week';

describe('weekOf', () => {
  it('runs from Monday to Sunday', () => {
    expect(weekOf(new Date(2027, 1, 17))).toEqual({ from: '2027-02-15', to: '2027-02-21' });
  });

  it('counts Sunday as the last day of the week', () => {
    expect(weekOf(new Date(2027, 1, 21))).toEqual({ from: '2027-02-15', to: '2027-02-21' });
  });
});

describe('addDays', () => {
  it('crosses month ends', () => {
    expect(addDays('2027-02-25', 14)).toBe('2027-03-11');
  });
});
