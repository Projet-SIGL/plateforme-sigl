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
