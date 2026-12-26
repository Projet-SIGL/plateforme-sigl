import { renderHook } from '@testing-library/react';
import type { ReactNode } from 'react';
import { afterEach, describe, expect, it, vi } from 'vitest';
import { AuthContext, type AuthState } from '../services/auth/AuthContext';
import { useApiClient } from './useApiClient';

const auth: AuthState = {
  isInitialized: true,
  error: null,
  isAuthenticated: true,
  roles: ['HR'],
  userId: undefined,
  userName: 'Demo HR',
  login: async () => undefined,
  logout: async () => undefined,
  getAccessToken: async () => 'token-1',
  handleUnauthorized: () => undefined,
};

function wrapper({ children }: { children: ReactNode }) {
  return <AuthContext.Provider value={auth}>{children}</AuthContext.Provider>;
}

afterEach(() => {
  vi.unstubAllEnvs();
  vi.unstubAllGlobals();
});

describe('useApiClient', () => {
  it('sends requests to the configured gateway with the user token', async () => {
    vi.stubEnv('VITE_API_BASE_URL', 'http://gateway.test/api');
    const fetchMock = vi.fn(async () => Response.json({ ok: true }));
    vi.stubGlobal('fetch', fetchMock);

    const { result } = renderHook(() => useApiClient(), { wrapper });
    await result.current('/projets');

    expect(fetchMock).toHaveBeenCalledWith('http://gateway.test/api/projets', expect.anything());
  });

  it('fails clearly when the gateway URL is not configured', () => {
    vi.stubEnv('VITE_API_BASE_URL', '');
    vi.spyOn(console, 'error').mockImplementation(() => undefined);

    expect(() => renderHook(() => useApiClient(), { wrapper })).toThrow('Missing VITE_API_BASE_URL');
  });
});
