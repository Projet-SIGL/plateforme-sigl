import type Keycloak from 'keycloak-js';
import { useCallback, useEffect, useMemo, useState, type ReactNode } from 'react';
import { isRole, type Role } from '../../types/role';
import { AuthContext, type AuthState } from './AuthContext';
import { MIN_TOKEN_VALIDITY_SECONDS, startKeycloakSession } from './keycloakSession';

interface SessionSnapshot {
  isInitialized: boolean;
  isUnavailable: boolean;
  isAuthenticated: boolean;
  roles: readonly Role[];
  userName: string | undefined;
}

const NOT_INITIALIZED: SessionSnapshot = {
  isInitialized: false,
  isUnavailable: false,
  isAuthenticated: false,
  roles: [],
  userName: undefined,
};

const UNAVAILABLE: SessionSnapshot = { ...NOT_INITIALIZED, isInitialized: true, isUnavailable: true };

function readSession(client: Keycloak): SessionSnapshot {
  const isAuthenticated = client.authenticated === true;
  if (!isAuthenticated) {
    return { ...NOT_INITIALIZED, isInitialized: true };
  }
  // Roles unknown to the platform (Keycloak defaults such as offline_access) are ignored.
  const roles = (client.tokenParsed?.realm_access?.roles ?? []).filter(isRole);
  const name: unknown = client.idTokenParsed?.name ?? client.idTokenParsed?.preferred_username;
  return {
    isInitialized: true,
    isUnavailable: false,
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

  const markUnavailable = useCallback((error: unknown) => {
    console.error('Keycloak is unavailable', error);
    setSession(UNAVAILABLE);
  }, []);

  useEffect(() => {
    startKeycloakSession(client, () => setSession(readSession(client)), markUnavailable);
  }, [client, markUnavailable]);

  const login = useCallback(() => client.login().catch(markUnavailable), [client, markUnavailable]);
  const logout = useCallback(() => client.logout({ redirectUri: window.location.origin }), [client]);
  const getAccessToken = useCallback(async () => {
    try {
      await client.updateToken(MIN_TOKEN_VALIDITY_SECONDS);
    } catch (error) {
      // The SSO session has ended (idle timeout, logout elsewhere): drop the stale tokens.
      client.clearToken();
      setSession(readSession(client));
      throw error;
    }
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
