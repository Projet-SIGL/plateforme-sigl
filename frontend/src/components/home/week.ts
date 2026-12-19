import { isoLocalDate } from '../dashboard/period';

/** Monday and Sunday of the week of the given day, as ISO local dates. */
export function weekOf(day: Date): { from: string; to: string } {
  // getDay() is 0 on Sunday: count Sunday as the 7th day of the week, as in France.
  const offset = (day.getDay() + 6) % 7;
  const monday = new Date(day.getFullYear(), day.getMonth(), day.getDate() - offset);
  const sunday = new Date(monday.getFullYear(), monday.getMonth(), monday.getDate() + 6);
  return { from: isoLocalDate(monday), to: isoLocalDate(sunday) };
}

/** The ISO local date `days` days after `isoDate`. */
export function addDays(isoDate: string, days: number): string {
  const [year, month, day] = isoDate.split('-').map(Number);
  return isoLocalDate(new Date(year, month - 1, day + days));
}
