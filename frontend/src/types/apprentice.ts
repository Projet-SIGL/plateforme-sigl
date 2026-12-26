/** An apprentice as the Apprentis service lists it (`GET /api/apprentis`, `/api/apprentis/moi`). */
export interface ApprenticeSummary {
  id: string;
  name: string;
  schoolId: string | null;
  masterId: string | null;
}

/** Skills and technologies an apprentice declares (story P02). */
export interface ApprenticeProfile {
  apprenticeId: string;
  skills: string[];
  technologies: string[];
}

/** Body of `PATCH /api/apprentis/{id}/profil`: a list left out is kept as it is. */
export interface ApprenticeProfileChange {
  skills?: string[];
  technologies?: string[];
}

/** Apprentice file (story M01), read by HR, the apprentice's master and the apprentice. */
export interface ApprenticeFile {
  id: string;
  name: string;
  schoolId: string | null;
  /** Account id of the apprenticeship master. */
  masterId: string | null;
  archived: boolean;
  skills: string[];
  technologies: string[];
}

/** Kinds of work-study calendar periods: at school, in the company, or an exam. */
export type PeriodType = 'CLASS' | 'COMPANY' | 'EXAM';

export interface CalendarPeriod {
  id: string;
  type: PeriodType;
  /** ISO local dates, both included. */
  start: string;
  end: string;
}
