import type { VisibilityLevel } from '../theme/theme';

/** Values of the `ProjectStatus` enumeration of the Projets service. */
export type ProjectStatus = 'DRAFT' | 'IN_PROGRESS' | 'SUSPENDED' | 'CLOSED' | 'ARCHIVED';

/** Dates are ISO local dates (`2027-01-15`), without time zone, as the service sends them. */
export interface Project {
  id: string;
  name: string;
  description: string;
  client: string;
  startDate: string;
  endDate: string;
  visibilityLevel: VisibilityLevel;
  status: ProjectStatus;
  /** User account id (Keycloak subject) of the project manager. */
  projectManagerId: string;
}

export interface Team {
  id: string;
  name: string;
  /** User account ids (Keycloak subjects) of the team members. */
  memberIds: string[];
}

export interface Milestone {
  id: string;
  label: string;
  dueDate: string;
  /** Null until the milestone is reached. */
  reachedAt: string | null;
}

/** Project page data, as returned by `GET /api/projets/{id}`. Milestones come sorted by due date. */
export interface ProjectDetails {
  project: Project;
  teams: Team[];
  milestones: Milestone[];
}
