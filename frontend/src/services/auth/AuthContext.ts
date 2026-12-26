import { createContext } from 'react';
import type { Role } from '../../types/role';

/**
 * - `unavailable`: Keycloak cannot be reached, the login page would only show a browser error.
 * - `session-rejected`: the gateway keeps rejecting fresh tokens, a new login would loop.
 */
export type AuthError = 'unavailable' | 'session-rejected';

export interface AuthState {
  /** False until Keycloak has checked for an existing single sign-on session. */
  isInitialized: boolean;
  isAuthenticated: boolean;
  /** Set when protected pages must show an error instead of sending the user to the login. */
  error: AuthError | null;
  roles: readonly Role[];
  /** Account id (Keycloak `sub`), the id the services store, e.g. as an apprentice's master. */
  userId: string | undefined;
  /** Display name from the ID token, when the user is authenticated. */
  userName: string | undefined;
  login: () => Promise<void>;
  logout: () => Promise<void>;
  /**
   * Returns a valid access token, refreshing it first when it is about to expire. When the
   * session has ended, it drops the session (so that `ProtectedRoute` sends the user to the
   * login page) and rejects with a `SessionExpiredError`.
   */
  getAccessToken: () => Promise<string>;
  /** Called when the gateway answers 401: logs in again, unless that would start a loop. */
  handleUnauthorized: () => void;
}

export const AuthContext = createContext<AuthState | null>(null);
