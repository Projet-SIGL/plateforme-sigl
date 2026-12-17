const FRENCH_LONG_DATE = new Intl.DateTimeFormat('fr-FR', { dateStyle: 'long' });

/**
 * Formats an ISO local date (`2027-01-15`) as « 15 janvier 2027 ». The date is built from its
 * parts because `new Date('2027-01-15')` is read as UTC midnight and shows the day before in
 * time zones west of Greenwich.
 */
export function formatLocalDate(isoDate: string): string {
  const [year, month, day] = isoDate.split('-').map(Number);
  return FRENCH_LONG_DATE.format(new Date(year, month - 1, day));
}
