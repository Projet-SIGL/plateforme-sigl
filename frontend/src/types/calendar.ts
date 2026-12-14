/**
 * Calendar period types returned by the Apprentis & alternance service. Unavailabilities (P09),
 * meetings and milestones join the schedule in later sprints.
 */
export type CalendarPeriodType = 'CLASS' | 'EXAM' | 'COMPANY';

/** A dated period of the work-study calendar. Dates are ISO `yyyy-MM-dd`, both inclusive. */
export interface CalendarPeriod {
  id: string;
  type: CalendarPeriodType;
  start: string;
  end: string;
}

/** Inclusive date range shown by the calendar, sent as `debut` and `fin`. */
export interface DateRange {
  from: string;
  to: string;
}
