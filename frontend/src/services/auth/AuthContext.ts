import { createContext } from 'react';
import type { Role } from '../../types/role';

export interface AuthState {
  /** False until Keycloak has checked for an existing single sign-on session. */
  isInitialized: boolean;
  isAuthenticated: boolean;
  roles: readonly Role[];
  /** Display name from the ID token, when the user is authenticated. */
  userName: string | undefined;
  login: () => Promise<void>;
  logout: () => Promise<void>;
  /** Returns a valid access token, refreshing it first when it is about to expire. */
  getAccessToken: () => Promise<string>;
}

export const AuthContext = createContext<AuthState | null>(null);
