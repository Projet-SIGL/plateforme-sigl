import type Keycloak from 'keycloak-js';

/** Refresh the access token when it expires within this delay, so that no API call carries an expired token. */
export const MIN_TOKEN_VALIDITY_SECONDS = 30;

// A Keycloak instance can be initialized only once, but StrictMode runs effects twice.
const initializedClients = new WeakSet<Keycloak>();

/**
 * Wires the Keycloak events to `onSessionChange`, then checks once for an existing single
 * sign-on session (Authorization Code flow with PKCE), without forcing a login.
 *
 * The token is deliberately not refreshed in the background (no `onTokenExpired` handler):
 * a refresh counts as session activity in Keycloak, so an idle open tab would stay signed in
 * until the SSO maximum lifespan instead of the idle timeout. It is refreshed only before an
 * API call, by `getAccessToken`.
 */
export function startKeycloakSession(
  client: Keycloak,
  onSessionChange: () => void,
  onUnavailable: (error: unknown) => void,
): void {
  // keycloak-js requires the callbacks to be set before init().
  client.onAuthSuccess = onSessionChange;
  client.onAuthRefreshSuccess = onSessionChange;
  client.onAuthLogout = onSessionChange;

  if (initializedClients.has(client)) {
    return;
  }
  initializedClients.add(client);
  client
    .init({ onLoad: 'check-sso', pkceMethod: 'S256', checkLoginIframe: false })
    .then(onSessionChange)
    .catch(onUnavailable);
}
