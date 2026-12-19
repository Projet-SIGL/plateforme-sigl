import type Keycloak from 'keycloak-js';
import type { KeycloakTokenParsed } from 'keycloak-js';
import { vi } from 'vitest';

interface FakeKeycloakOptions {
  authenticated?: boolean;
  roles?: string[];
  token?: string;
}

/** Minimal stand-in for keycloak-js: only the members that KeycloakProvider uses. */
export function createFakeKeycloak({ authenticated = false, roles = [], token = 'access-token' }: FakeKeycloakOptions = {}) {
  const fake = {
    authenticated: false,
    token: undefined as string | undefined,
    tokenParsed: undefined as KeycloakTokenParsed | undefined,
    idTokenParsed: undefined as KeycloakTokenParsed | undefined,
    onAuthSuccess: undefined as (() => void) | undefined,
    onAuthRefreshSuccess: undefined as (() => void) | undefined,
    onAuthLogout: undefined as (() => void) | undefined,
    onTokenExpired: undefined as (() => void) | undefined,
    init: vi.fn(async () => {
      if (authenticated) {
        fake.authenticated = true;
        fake.token = token;
        fake.tokenParsed = { sub: 'account-demo', realm_access: { roles } };
        fake.idTokenParsed = { name: 'Demo Apprentice' };
      }
      return authenticated;
    }),
    login: vi.fn(async () => undefined),
    logout: vi.fn(async () => undefined),
    updateToken: vi.fn(async () => false),
    clearToken: vi.fn(() => {
      fake.authenticated = false;
      fake.token = undefined;
      fake.tokenParsed = undefined;
    }),
  };
  // The fake implements only part of the Keycloak class, hence the double cast.
  return { fake, client: fake as unknown as Keycloak };
}
