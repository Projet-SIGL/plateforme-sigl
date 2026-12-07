import type Keycloak from 'keycloak-js';

/** Refresh the access token when it expires within this delay, so that no API call carries an expired token. */
export const MIN_TOKEN_VALIDITY_SECONDS = 30;

// A Keycloak instance can be initialized only once, but StrictMode runs effects twice.
const initializedClients = new WeakSet<Keycloak>();

/**
 * Wires the Keycloak events to `onSessionChange`, then checks once for an existing single
 * sign-on session (Authorization Code flow with PKCE), without forcing a login.
 */
export function startKeycloakSession(client: Keycloak, onSessionChange: () => void): void {
  // keycloak-js requires the callbacks to be set before init().
  client.onAuthSuccess = onSessionChange;
  client.onAuthRefreshSuccess = onSessionChange;
  client.onAuthLogout = onSessionChange;
  client.onTokenExpired = () => {
    client.updateToken(MIN_TOKEN_VALIDITY_SECONDS).catch(() => {
      // The SSO session has ended (idle timeout, logout elsewhere): drop the stale tokens.
      client.clearToken();
      onSessionChange();
    });
  };

  if (initializedClients.has(client)) {
    return;
  }
  initializedClients.add(client);
  client
    .init({ onLoad: 'check-sso', pkceMethod: 'S256', checkLoginIframe: false })
    .then(onSessionChange)
    .catch((error: unknown) => {
      console.error('Keycloak initialization failed', error);
      onSessionChange();
    });
}
