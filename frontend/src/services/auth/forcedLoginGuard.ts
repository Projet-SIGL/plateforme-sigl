/**
 * Detects a login loop: the gateway rejects (401) tokens that Keycloak has just issued, for
 * instance when the issuer or the audience is misconfigured. The SSO cookie then logs the user
 * in silently and the next call fails again, so the browser would bounce between the
 * application and Keycloak forever.
 *
 * The time of the last forced login survives the redirect in sessionStorage (it holds no token).
 */
const FORCED_LOGIN_KEY = 'sigl.auth.forcedLoginAt';

export const LOGIN_LOOP_WINDOW_MS = 60_000;

export function wasLoginForcedRecently(now: number = Date.now()): boolean {
  try {
    const forcedAt = Number(window.sessionStorage.getItem(FORCED_LOGIN_KEY));
    return forcedAt > 0 && now - forcedAt < LOGIN_LOOP_WINDOW_MS;
  } catch {
    // Storage blocked by the browser: no loop detection, the redirect still happens.
    return false;
  }
}

export function recordForcedLogin(now: number = Date.now()): void {
  try {
    window.sessionStorage.setItem(FORCED_LOGIN_KEY, String(now));
  } catch {
    // Same as above: nothing to record.
  }
}

/**
 * Called on an explicit logout. The next login needs the user's credentials, so it cannot loop
 * silently, and a 401 after it deserves a new login rather than the "session rejected" error.
 */
export function clearForcedLogin(): void {
  try {
    window.sessionStorage.removeItem(FORCED_LOGIN_KEY);
  } catch {
    // Storage blocked: nothing was recorded.
  }
}
