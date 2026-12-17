/**
 * The Keycloak session can no longer give an access token (idle timeout, logout elsewhere).
 * Retrying cannot help: the user has to log in again.
 */
export class SessionExpiredError extends Error {
  constructor(cause: unknown) {
    super('The Keycloak session has expired', { cause });
    this.name = 'SessionExpiredError';
  }
}
