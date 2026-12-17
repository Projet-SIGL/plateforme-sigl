/**
 * Name of an employee, as returned by `GET /api/employes?userIds=` (Apprentis service).
 * First and last names are null when the account has none.
 */
export interface EmployeeName {
  /** User account id (Keycloak subject), the id other services store. */
  userId: string;
  firstName: string | null;
  lastName: string | null;
}
