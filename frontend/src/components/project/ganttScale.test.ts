import { describe, expect, it } from 'vitest';
import { barPosition } from './ganttScale';

describe('barPosition', () => {
  it('places whole days on the chart, both ends included', () => {
    // 10 days chart, bar on days 3 to 4.
    expect(barPosition('2027-01-03', '2027-01-04', '2027-01-01', '2027-01-10')).toEqual({ left: 20, width: 20 });
  });

  it('cuts a bar that starts before or ends after the chart', () => {
    expect(barPosition('2026-12-01', '2027-02-01', '2027-01-01', '2027-01-10')).toEqual({ left: 0, width: 100 });
  });

  it('is not shifted by a change to summer time', () => {
    expect(barPosition('2027-03-29', '2027-03-29', '2027-03-27', '2027-03-30')).toEqual({ left: 50, width: 25 });
  });
});
