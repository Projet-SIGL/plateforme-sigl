/** Values of the `AssignmentStatus` enumeration of the Projets service. */
export type AssignmentStatus = 'PROPOSED' | 'VALIDATED' | 'REJECTED' | 'ENDED';

export interface GanttBar {
  assignmentId: string;
  role: string;
  assignmentRate: number;
  status: AssignmentStatus;
  startDate: string;
  endDate: string;
}

/** Days, both included, where a member's assignments on all projects exceed 100 %. */
export interface Overload {
  start: string;
  end: string;
  totalRate: number;
}

export interface GanttRow {
  /** Account id of the team member or assigned apprentice. */
  userId: string;
  assignments: GanttBar[];
  overloads: Overload[];
}

/** Team workload of a project (story C15), as returned by `GET /api/projets/{id}/charge`. */
export interface TeamGantt {
  projectId: string;
  from: string;
  to: string;
  members: GanttRow[];
}
