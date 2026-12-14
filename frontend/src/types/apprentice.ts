/** Apprentice file as returned by `GET /api/apprentis/moi`. */
export interface Apprentice {
  id: string;
  name: string;
  schoolId: string;
  masterId: string | null;
}
