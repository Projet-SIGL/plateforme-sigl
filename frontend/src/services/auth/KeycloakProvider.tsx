import type Keycloak from 'keycloak-js';
import { useCallback, useEffect, useMemo, useState, type ReactNode } from 'react';
import { isRole, type Role } from '../../types/role';
import { AuthContext, type AuthState } from './AuthContext';
import { MIN_TOKEN_VALIDITY_SECONDS, startKeycloakSession } from './keycloakSession';


interface SessionSnapshot {
  isInitialized: boolean;
  isAuthenticated: boolean;
  roles: readonly Role[];
  userName: string | undefined;
}

const NOT_INITIALIZED: SessionSnapshot = {
  isInitialized: false,
  isAuthenticated: false,
  roles: [],
  userName: undefined,
};

function readSession(client: Keycloak): SessionSnapshot {
  const isAuthenticated = client.authenticated === true;
  if (!isAuthenticated) {
    return { isInitialized: true, isAuthenticated: false, roles: [], userName: undefined };
  }
  // Roles unknown to the platform (Keycloak defaults such as offline_access) are ignored.
  const roles = (client.tokenParsed?.realm_access?.roles ?? []).filter(isRole);
  const name: unknown = client.idTokenParsed?.name ?? client.idTokenParsed?.preferred_username;
  return {
    isInitialized: true,
    isAuthenticated: true,
    roles,
    userName: typeof name === 'string' ? name : undefined,
  };
}

interface KeycloakProviderProps {
  /** Injected so that tests can pass a fake; the application passes `createKeycloakClient()`. */
  client: Keycloak;
  children: ReactNode;
}

/**
 * Checks for an existing single sign-on session (Authorization Code flow with PKCE) and shares
 * the session state through `useAuth()`. It never forces a login: `ProtectedRoute` does that.
 */
export function KeycloakProvider({ client, children }: KeycloakProviderProps) {
  const [session, setSession] = useState<SessionSnapshot>(NOT_INITIALIZED);

  useEffect(() => {
    startKeycloakSession(client, () => setSession(readSession(client)));
  }, [client]);

  const login = useCallback(() => client.login(), [client]);
  const logout = useCallback(() => client.logout({ redirectUri: window.location.origin }), [client]);
  const getAccessToken = useCallback(async () => {
    await client.updateToken(MIN_TOKEN_VALIDITY_SECONDS);
    if (!client.token) {
      throw new Error('No access token: the user is not authenticated');
    }
    return client.token;
  }, [client]);

  const value = useMemo<AuthState>(
    () => ({ ...session, login, logout, getAccessToken }),
    [session, login, logout, getAccessToken],
  );

  return <AuthContext.Provider value={value}>{children}</AuthContext.Provider>;
}
