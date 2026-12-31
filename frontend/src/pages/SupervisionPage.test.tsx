import { ThemeProvider } from '@mui/material';
import { QueryClient, QueryClientProvider } from '@tanstack/react-query';
import { render, screen, within } from '@testing-library/react';
import { afterEach, beforeEach, describe, expect, it, vi } from 'vitest';
import { AuthContext, type AuthState } from '../services/auth/AuthContext';
import { theme } from '../theme/theme';
import { SupervisionPage } from './SupervisionPage';

const auth: AuthState = {
  isInitialized: true, error: null, isAuthenticated: true, roles: ['ADMIN'], userName: 'Admin',
  login: async () => undefined, logout: async () => undefined, getAccessToken: async () => 'test-access-token',
  handleUnauthorized: () => undefined,
};

function renderPage() {
  const client = new QueryClient({ defaultOptions: { queries: { retry: false } } });
  return render(<ThemeProvider theme={theme}><AuthContext.Provider value={auth}><QueryClientProvider client={client}><SupervisionPage /></QueryClientProvider></AuthContext.Provider></ThemeProvider>);
}

beforeEach(() => vi.stubEnv('VITE_API_BASE_URL', 'http://gateway.test/api'));
afterEach(() => { vi.unstubAllEnvs(); vi.unstubAllGlobals(); });

describe('SupervisionPage', () => {
  it('requests the gateway endpoint and shows service states and check time', async () => {
    const fetchMock = vi.fn(async (input: RequestInfo | URL, init?: RequestInit) => {
      void input;
      void init;
      return Response.json([
      { service: 'apprentis', status: 'UP', checkedAt: '2026-12-29T00:00:00Z' },
      { service: 'projets', status: 'DOWN', checkedAt: '2026-12-29T00:01:00Z' },
      ]);
    });
    vi.stubGlobal('fetch', fetchMock);
    renderPage();
    const table = await screen.findByRole('table', { name: 'État des services' });
    expect(within(table).getByRole('row', { name: /Apprentis UP/ })).toBeInTheDocument();
    expect(within(table).getByRole('row', { name: /Projets DOWN/ })).toBeInTheDocument();
    expect(within(table).getAllByText(/29 déc\. 2026/)).toHaveLength(2);
    expect(fetchMock).toHaveBeenCalledWith('http://gateway.test/api/supervision', expect.anything());
    const headers = fetchMock.mock.calls[0]?.[1]?.headers as Headers;
    expect(headers.get('Authorization')).toBe('Bearer test-access-token');
  });

  it('shows loading while the request is pending', () => {
    vi.stubGlobal('fetch', vi.fn(() => new Promise<Response>(() => undefined)));
    renderPage();
    expect(screen.getByLabelText('Chargement de l’état des services')).toBeInTheDocument();
  });

  it('shows a useful error when the request fails', async () => {
    vi.stubGlobal('fetch', vi.fn(async () => new Response(null, { status: 503 })));
    renderPage();
    expect(await screen.findByRole('alert')).toHaveTextContent('Impossible de charger l’état des services');
  });

  it('renders an empty service list gracefully', async () => {
    vi.stubGlobal('fetch', vi.fn(async () => Response.json([])));
    renderPage();
    expect(await screen.findByText('Aucun service à afficher.')).toBeInTheDocument();
  });
});
