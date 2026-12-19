import type Keycloak from 'keycloak-js';
import { useCallback, useEffect, useMemo, useState, type ReactNode } from 'react';
import { isRole, type Role } from '../../types/role';
import { AuthContext, type AuthError, type AuthState } from './AuthContext';
import { clearForcedLogin, recordForcedLogin, wasLoginForcedRecently } from './forcedLoginGuard';
import { MIN_TOKEN_VALIDITY_SECONDS, startKeycloakSession } from './keycloakSession';
import { SessionExpiredError } from './SessionExpiredError';

interface SessionSnapshot {
  isInitialized: boolean;
  isAuthenticated: boolean;
  error: AuthError | null;
  roles: readonly Role[];
  userId: string | undefined;
  userName: string | undefined;
}

const NOT_INITIALIZED: SessionSnapshot = {
  isInitialized: false,
  isAuthenticated: false,
  error: null,
  roles: [],
  userId: undefined,
  userName: undefined,
};

const UNAVAILABLE: SessionSnapshot = { ...NOT_INITIALIZED, isInitialized: true, error: 'unavailable' };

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
    isAuthenticated: true,
    error: null,
    roles,
    userId: client.tokenParsed?.sub,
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
  const logout = useCallback(() => {
    clearForcedLogin();
    return client.logout({ redirectUri: window.location.origin });
  }, [client]);

  const getAccessToken = useCallback(async () => {
    try {
      await client.updateToken(MIN_TOKEN_VALIDITY_SECONDS);
    } catch (error) {
      // The SSO session has ended (idle timeout, logout elsewhere): drop the stale tokens.
      client.clearToken();
      setSession(readSession(client));
      throw new SessionExpiredError(error);
    }
    if (!client.token) {
      throw new SessionExpiredError(new Error('No access token: the user is not authenticated'));
    }
    return client.token;
  }, [client]);

  const handleUnauthorized = useCallback(() => {
    if (wasLoginForcedRecently()) {
      setSession((current) => ({ ...current, error: 'session-rejected' }));
      return;
    }
    recordForcedLogin();
    void login();
  }, [login]);

  const value = useMemo<AuthState>(
    () => ({ ...session, login, logout, getAccessToken, handleUnauthorized }),
    [session, login, logout, getAccessToken, handleUnauthorized],
  );

  return <AuthContext.Provider value={value}>{children}</AuthContext.Provider>;
}
