import { createContext } from 'react';
import type { Role } from '../../types/role';

export interface AuthState {
  /** False until Keycloak has checked for an existing single sign-on session. */
  isInitialized: boolean;
  /** True when Keycloak cannot be reached: the login page would only show a browser error. */
  isUnavailable: boolean;
  isAuthenticated: boolean;
  roles: readonly Role[];
  /** Display name from the ID token, when the user is authenticated. */
  userName: string | undefined;
  login: () => Promise<void>;
  logout: () => Promise<void>;
  /**
   * Returns a valid access token, refreshing it first when it is about to expire. When the
   * session has ended, it drops the session (so that `ProtectedRoute` sends the user to the
   * login page) and rejects.
   */
  getAccessToken: () => Promise<string>;
}

export const AuthContext = createContext<AuthState | null>(null);
