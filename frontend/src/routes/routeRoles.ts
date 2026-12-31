import type { Role } from '../types/role';

/**
 * Roles allowed on each route of the navigation tree (Part 1 §6). The layout uses the same
 * lists to show only the links a user can open. The gateway and the services check rights
 * again (R7, R8): these lists only shape the interface.
 */
export const ROUTE_ROLES = {
  schedule: ['APPRENTICE', 'MASTER', 'HR', 'SCHOOL'],
  apprentices: ['HR', 'MASTER', 'SCHOOL', 'MANAGEMENT', 'ADMIN'],
  apprenticeDetails: ['HR', 'MASTER', 'APPRENTICE', 'SCHOOL', 'ADMIN'],
  apprenticeAppraisals: ['PROJECT_MANAGER', 'MASTER', 'HR', 'APPRENTICE', 'SCHOOL'],
  // SCHOOL never reaches /projets/** (R7).
  projects: ['APPRENTICE', 'HR', 'PROJECT_MANAGER', 'MASTER', 'COLLABORATOR', 'MANAGEMENT', 'ADMIN'],
  projectAssignment: ['PROJECT_MANAGER', 'ADMIN'],
  projectMeetings: ['PROJECT_MANAGER', 'APPRENTICE', 'COLLABORATOR', 'MASTER'],
  dashboard: ['HR', 'MANAGEMENT', 'ADMIN'],
  supervision: ['ADMIN'],
} as const satisfies Record<string, readonly Role[]>;

export function hasAnyRole(userRoles: readonly Role[], allowedRoles: readonly Role[]): boolean {
  return allowedRoles.some((role) => userRoles.includes(role));
}
