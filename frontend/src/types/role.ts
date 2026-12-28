/**
 * Keycloak realm roles of the platform (glossary and access rights matrix, Part 2 §6).
 * A user may hold several roles and then gets the union of their rights.
 */
export const ROLES = [
  'ADMIN',
  'HR',
  'MANAGEMENT',
  'PROJECT_MANAGER',
  'APPRENTICE',
  'MASTER',
  'COLLABORATOR',
  'SCHOOL',
] as const;

export type Role = (typeof ROLES)[number];

export function isRole(value: string): value is Role {
  return (ROLES as readonly string[]).includes(value);
}

/** Role names shown to users, as in the legend of the navigation tree (Part 1 §6). */
export const ROLE_LABELS: Record<Role, string> = {
  ADMIN: 'Administrateur',
  HR: 'Responsable RH',
  MANAGEMENT: 'Direction',
  PROJECT_MANAGER: 'Chef de projet',
  APPRENTICE: 'Apprenti',
  MASTER: 'Maître d’apprentissage',
  COLLABORATOR: 'Collaborateur',
  SCHOOL: 'École',
};
