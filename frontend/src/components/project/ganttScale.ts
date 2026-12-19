const DAY_MS = 24 * 60 * 60 * 1000;

/** Days since the epoch of an ISO local date, computed in UTC so that daylight saving is ignored. */
function dayNumber(isoDate: string): number {
  const [year, month, day] = isoDate.split('-').map(Number);
  return Date.UTC(year, month - 1, day) / DAY_MS;
}

/**
 * Position of the days `[start, end]` (both included) on a chart covering `[from, to]`, as
 * percentages of its width, cut to the chart.
 */
export function barPosition(start: string, end: string, from: string, to: string): { left: number; width: number } {
  const first = dayNumber(from);
  const days = dayNumber(to) - first + 1;
  const left = Math.max(dayNumber(start) - first, 0);
  const right = Math.min(dayNumber(end) - first + 1, days);
  return { left: (left / days) * 100, width: (Math.max(right - left, 0) / days) * 100 };
}
