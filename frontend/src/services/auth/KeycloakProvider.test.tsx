import { act, render, screen, waitFor } from '@testing-library/react';
import { StrictMode } from 'react';
import { afterEach, describe, expect, it, vi } from 'vitest';
import { useAuth } from '../../hooks/useAuth';
import { createFakeKeycloak } from '../../test/fakeKeycloak';
import type { AuthState } from './AuthContext';
import { KeycloakProvider } from './KeycloakProvider';
import { MIN_TOKEN_VALIDITY_SECONDS } from './keycloakSession';
import { SessionExpiredError } from './SessionExpiredError';

const onAuthRender = vi.fn<(auth: AuthState) => void>();

/** The auth state seen by the last render. */
function latestAuth(): AuthState {
  const lastCall = onAuthRender.mock.lastCall;
  if (!lastCall) {
    throw new Error('AuthProbe has not rendered');
  }
  return lastCall[0];
}

function AuthProbe() {
  const auth = useAuth();
  onAuthRender(auth);
  if (auth.error) {
    return <p>{auth.error}</p>;
  }
  return <p>{auth.isInitialized ? `ready:${auth.isAuthenticated}` : 'loading'}</p>;
}

function renderProvider(client: Parameters<typeof KeycloakProvider>[0]['client']) {
  return render(
    <StrictMode>
      <KeycloakProvider client={client}>
        <AuthProbe />
      </KeycloakProvider>
    </StrictMode>,
  );
}

afterEach(() => {
  onAuthRender.mockReset();
  window.sessionStorage.clear();
  vi.restoreAllMocks();
});

describe('KeycloakProvider', () => {
  it('initializes Keycloak once with check-sso and PKCE, even under StrictMode', async () => {
    const { fake, client } = createFakeKeycloak();

    renderProvider(client);

    expect(await screen.findByText('ready:false')).toBeInTheDocument();
    expect(fake.init).toHaveBeenCalledTimes(1);
    expect(fake.init).toHaveBeenCalledWith({ onLoad: 'check-sso', pkceMethod: 'S256', checkLoginIframe: false });
  });

  it('exposes the platform roles of the access token and ignores the others', async () => {
    const { client } = createFakeKeycloak({ authenticated: true, roles: ['APPRENTICE', 'offline_access', 'HR'] });

    renderProvider(client);

    expect(await screen.findByText('ready:true')).toBeInTheDocument();
    expect(latestAuth().roles).toEqual(['APPRENTICE', 'HR']);
    expect(latestAuth().userName).toBe('Demo Apprentice');
    expect(latestAuth().userId).toBe('account-demo');
  });

  it('reports Keycloak as unavailable when it cannot be reached', async () => {
    const { fake, client } = createFakeKeycloak();
    fake.init.mockRejectedValueOnce(new Error('network error'));
    vi.spyOn(console, 'error').mockImplementation(() => undefined);

    renderProvider(client);

    expect(await screen.findByText('unavailable')).toBeInTheDocument();
  });

  it('does not refresh the token in the background, so the idle timeout still applies', async () => {
    const { fake, client } = createFakeKeycloak({ authenticated: true, roles: ['HR'] });

    renderProvider(client);
    await screen.findByText('ready:true');

    expect(fake.onTokenExpired).toBeUndefined();
    expect(fake.updateToken).not.toHaveBeenCalled();
  });

  it('drops the session when the token can no longer be refreshed before an API call', async () => {
    const { fake, client } = createFakeKeycloak({ authenticated: true, roles: ['HR'] });
    renderProvider(client);
    await screen.findByText('ready:true');
    fake.updateToken.mockRejectedValueOnce(new Error('session expired'));

    await act(async () => {
      await expect(latestAuth().getAccessToken()).rejects.toBeInstanceOf(SessionExpiredError);
    });

    expect(fake.clearToken).toHaveBeenCalled();
    expect(await screen.findByText('ready:false')).toBeInTheDocument();
  });

  it('returns a refreshed access token for API calls', async () => {
    const { fake, client } = createFakeKeycloak({ authenticated: true, roles: ['HR'], token: 'token-1' });
    renderProvider(client);
    await screen.findByText('ready:true');

    await expect(latestAuth().getAccessToken()).resolves.toBe('token-1');
    expect(fake.updateToken).toHaveBeenCalledWith(MIN_TOKEN_VALIDITY_SECONDS);
  });

  it('refuses to give a token to an anonymous user', async () => {
    const { fake, client } = createFakeKeycloak();
    fake.updateToken.mockRejectedValueOnce(new Error('not authenticated'));
    renderProvider(client);
    await screen.findByText('ready:false');

    await expect(latestAuth().getAccessToken()).rejects.toBeInstanceOf(SessionExpiredError);
  });

  it('logs out back to the application home page', async () => {
    const { fake, client } = createFakeKeycloak({ authenticated: true });
    renderProvider(client);
    await screen.findByText('ready:true');

    await latestAuth().logout();

    expect(fake.logout).toHaveBeenCalledWith({ redirectUri: window.location.origin });
  });

  it('forgets the last forced login on logout, so the next login is not taken for a loop', async () => {
    const { client } = createFakeKeycloak({ authenticated: true });
    window.sessionStorage.setItem('sigl.auth.forcedLoginAt', String(Date.now()));
    renderProvider(client);
    await screen.findByText('ready:true');

    await latestAuth().logout();

    expect(window.sessionStorage.getItem('sigl.auth.forcedLoginAt')).toBeNull();
  });
});

describe('useAuth', () => {
  it('fails clearly outside the provider', () => {
    vi.spyOn(console, 'error').mockImplementation(() => undefined);

    expect(() => render(<AuthProbe />)).toThrow('useAuth must be used inside <KeycloakProvider>');
  });
});

describe('KeycloakProvider login', () => {
  it('delegates login to Keycloak', async () => {
    const { fake, client } = createFakeKeycloak();
    renderProvider(client);
    await screen.findByText('ready:false');

    await latestAuth().login();

    await waitFor(() => expect(fake.login).toHaveBeenCalledTimes(1));
  });

  it('reports Keycloak as unavailable when the login redirect fails', async () => {
    const { fake, client } = createFakeKeycloak();
    renderProvider(client);
    await screen.findByText('ready:false');
    fake.login.mockRejectedValueOnce(new Error('network error'));
    vi.spyOn(console, 'error').mockImplementation(() => undefined);

    await act(async () => {
      await latestAuth().login();
    });

    expect(await screen.findByText('unavailable')).toBeInTheDocument();
  });
});

describe('KeycloakProvider on a 401 from the gateway', () => {
  it('logs in again the first time', async () => {
    const { fake, client } = createFakeKeycloak({ authenticated: true, roles: ['HR'] });
    renderProvider(client);
    await screen.findByText('ready:true');

    act(() => latestAuth().handleUnauthorized());

    await waitFor(() => expect(fake.login).toHaveBeenCalledTimes(1));
  });

  it('shows an error instead of looping when the previous forced login was less than a minute ago', async () => {
    const { fake, client } = createFakeKeycloak({ authenticated: true, roles: ['HR'] });
    window.sessionStorage.setItem('sigl.auth.forcedLoginAt', String(Date.now() - 5_000));
    renderProvider(client);
    await screen.findByText('ready:true');

    act(() => latestAuth().handleUnauthorized());

    expect(await screen.findByText('session-rejected')).toBeInTheDocument();
    expect(fake.login).not.toHaveBeenCalled();
  });

  it('keeps the same handler across session changes, since the query client is created with the first one', async () => {
    const { client } = createFakeKeycloak({ authenticated: true, roles: ['HR'] });
    renderProvider(client);
    await screen.findByText('ready:true');
    const firstHandler = onAuthRender.mock.calls[0][0].handleUnauthorized;
    window.sessionStorage.setItem('sigl.auth.forcedLoginAt', String(Date.now()));

    act(() => latestAuth().handleUnauthorized());
    await screen.findByText('session-rejected');

    expect(latestAuth().handleUnauthorized).toBe(firstHandler);
  });
});
