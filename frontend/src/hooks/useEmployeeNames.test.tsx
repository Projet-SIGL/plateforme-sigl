import { QueryClient, QueryClientProvider } from '@tanstack/react-query';
import { renderHook, waitFor } from '@testing-library/react';
import type { ReactNode } from 'react';
import { afterEach, beforeEach, describe, expect, it, vi } from 'vitest';
import { AuthContext, type AuthState } from '../services/auth/AuthContext';
import type { EmployeeName } from '../types/employee';
import { compareByName, employeeNamesPath, MAX_USER_IDS_PER_REQUEST, useEmployeeNames } from './useEmployeeNames';

const auth: AuthState = {
  isInitialized: true,
  error: null,
  isAuthenticated: true,
  roles: ['COLLABORATOR'],
  userName: 'Demo Collaborator',
  login: async () => undefined,
  logout: async () => undefined,
  getAccessToken: async () => 'token-1',
  handleUnauthorized: () => undefined,
};

function wrapper({ children }: { children: ReactNode }) {
  const queryClient = new QueryClient({ defaultOptions: { queries: { retry: false } } });
  return (
    <AuthContext.Provider value={auth}>
      <QueryClientProvider client={queryClient}>{children}</QueryClientProvider>
    </AuthContext.Provider>
  );
}

const name = (userId: string, firstName: string | null, lastName: string | null): EmployeeName => ({
  userId,
  firstName,
  lastName,
});

beforeEach(() => {
  vi.stubEnv('VITE_API_BASE_URL', 'http://gateway.test/api');
});

afterEach(() => {
  vi.unstubAllEnvs();
  vi.unstubAllGlobals();
});

describe('employeeNamesPath', () => {
  it('targets the Apprentis service under the gateway prefix with comma-separated ids', () => {
    expect(employeeNamesPath(['a', 'b'])).toBe('/employes?userIds=a,b');
  });

  it('encodes each id so that it cannot add a parameter', () => {
    expect(employeeNamesPath(['a&admin=1'])).toBe('/employes?userIds=a%26admin%3D1');
  });
});

describe('compareByName', () => {
  it('sorts by last name, then first name, in French order, accounts without a name last', () => {
    const names = [
      name('1', 'Zoé', 'Durand'),
      name('2', null, null),
      name('3', 'Émile', 'Écuyer'),
      name('4', 'Adèle', 'Durand'),
    ];
    expect(names.sort(compareByName).map((n) => n.firstName)).toEqual(['Adèle', 'Zoé', 'Émile', null]);
  });

  it('breaks ties by the id compared as a string, as the service does', () => {
    const names = [name('b0', 'Alex', 'Durand'), name('a0', 'Alex', 'Durand')];
    expect(names.sort(compareByName).map((n) => n.userId)).toEqual(['a0', 'b0']);
  });
});

describe('useEmployeeNames', () => {
  it('settles on an empty list without calling the gateway', async () => {
    const fetchMock = vi.fn();
    vi.stubGlobal('fetch', fetchMock);

    const { result } = renderHook(() => useEmployeeNames([]), { wrapper });

    await waitFor(() => expect(result.current.isSuccess).toBe(true));
    expect(result.current.data).toEqual([]);
    expect(fetchMock).not.toHaveBeenCalled();
  });

  it('splits more ids than the service accepts into batches and merges them in name order', async () => {
    const ids = Array.from({ length: MAX_USER_IDS_PER_REQUEST + 1 }, (_, i) => `id-${String(i).padStart(2, '0')}`);
    const fetchMock = vi.fn(async (input: RequestInfo | URL) => {
      const requested = new URL(String(input)).searchParams.get('userIds')!.split(',');
      // Each batch answers in its own order; the last id is "Aaron", who must come first.
      return Response.json(requested.map((id) => name(id, id === 'id-50' ? 'Aaron' : 'Zed', 'Martin')));
    });
    vi.stubGlobal('fetch', fetchMock);

    const { result } = renderHook(() => useEmployeeNames(ids), { wrapper });

    await waitFor(() => expect(result.current.isSuccess).toBe(true));
    expect(fetchMock).toHaveBeenCalledTimes(2);
    expect(result.current.data).toHaveLength(MAX_USER_IDS_PER_REQUEST + 1);
    expect(result.current.data?.[0].firstName).toBe('Aaron');
  });
});
