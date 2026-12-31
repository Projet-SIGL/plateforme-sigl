import type { Period } from '../../types/dashboard';

/** Length of the default period, as the Projets service uses for the portfolio alerts. */
export const DEFAULT_PERIOD_DAYS = 90;

/** ISO local date (`2027-01-15`) of a day, in the user's time zone. */
export function isoLocalDate(day: Date): string {
  const pad = (value: number) => String(value).padStart(2, '0');
  return `${day.getFullYear()}-${pad(day.getMonth() + 1)}-${pad(day.getDate())}`;
}

/** From today to 90 days later. */
export function defaultPeriod(today: Date = new Date()): Period {
  const end = new Date(today.getFullYear(), today.getMonth(), today.getDate() + DEFAULT_PERIOD_DAYS);
  return { from: isoLocalDate(today), to: isoLocalDate(end) };
}

/** ISO dates sort as text, so comparing strings is enough. */
export function isValidPeriod({ from, to }: Period): boolean {
  return from !== '' && to !== '' && from <= to;
}
