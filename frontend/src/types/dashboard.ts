import type { ProjectStatus } from './project';

/** Reasons of the assignments dashboard alerts (story R07). */
export type AlertReason = 'FULL_LOAD' | 'SCHEDULE_CONFLICT';

export interface LateMilestone {
  milestoneId: string;
  projectId: string;
  projectName: string;
  label: string;
  dueDate: string;
}

export interface PortfolioAlert {
  /** Account id of the apprentice. */
  apprenticeId: string;
  reason: AlertReason;
  /** Null for a full load, which concerns the apprentice and not one project. */
  projectId: string | null;
  projectName: string | null;
  date: string | null;
  calendarEventType: string | null;
}

/** Portfolio dashboard (story L04), as returned by `GET /api/projets/portefeuille`. */
export interface Portfolio {
  projectsByStatus: Record<ProjectStatus, number>;
  /** Sorted by due date. */
  lateMilestones: LateMilestone[];
  alerts: PortfolioAlert[];
  alertsFrom: string;
  alertsTo: string;
}

/** Period of the dashboard, as ISO local dates. */
export interface Period {
  from: string;
  to: string;
}
