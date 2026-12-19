import { ThemeProvider } from '@mui/material';
import { QueryClient, QueryClientProvider } from '@tanstack/react-query';
import { render, screen, within } from '@testing-library/react';
import { MemoryRouter } from 'react-router';
import { afterEach, beforeEach, describe, expect, it, vi } from 'vitest';
import { AuthContext, type AuthState } from '../services/auth/AuthContext';
import { theme } from '../theme/theme';
import type { Role } from '../types/role';
import { HomePage } from './HomePage';

const ME = 'account-me';

function authFor(roles: Role[]): AuthState {
  return {
    isInitialized: true,
    error: null,
    isAuthenticated: true,
    roles,
    userId: ME,
    userName: 'Sophie Laurent',
    login: async () => undefined,
    logout: async () => undefined,
    getAccessToken: async () => 'token-1',
    handleUnauthorized: () => undefined,
  };
}

const routes: Record<string, unknown> = {
  '/apprentis/moi': { id: 'ap-1', name: 'Sophie Laurent', schoolId: null, masterId: null },
  '/apprentis/ap-1/calendrier': [
    { id: 'p1', type: 'CLASS', start: '2027-02-15', end: '2027-02-19' },
    { id: 'p2', type: 'COMPANY', start: '2027-02-22', end: '2027-03-05' },
  ],
  '/projets': [
    { id: 'pr-1', name: 'Intranet', projectManagerId: ME, status: 'IN_PROGRESS' },
    { id: 'pr-2', name: 'Autre', projectManagerId: 'someone-else', status: 'IN_PROGRESS' },
  ],
  '/projets/pr-1': {
    project: { id: 'pr-1', name: 'Intranet' },
    teams: [],
    milestones: [
      { id: 'ms-late', label: 'Maquettes', dueDate: '2027-02-10', reachedAt: null },
      { id: 'ms-soon', label: 'Recette', dueDate: '2027-02-25', reachedAt: null },
      { id: 'ms-far', label: 'Livraison', dueDate: '2027-06-30', reachedAt: null },
      { id: 'ms-done', label: 'Lancement', dueDate: '2027-01-10', reachedAt: '2027-01-09' },
    ],
  },
  '/apprentis': [
    { id: 'ap-2', name: 'Antoine Apprenti', schoolId: null, masterId: ME },
    { id: 'ap-3', name: 'Bérénice Autre', schoolId: null, masterId: 'someone-else' },
  ],
};

function stubGateway() {
  const fetchMock = vi.fn(async (input: RequestInfo | URL) => {
    const url = new URL(String(input));
    const path = url.pathname.replace(/^\/api/, '');
    if (path === '/projets/portefeuille') {
      return Response.json({
        projectsByStatus: {},
        lateMilestones: [{ milestoneId: 'm', projectId: 'pr-1', projectName: 'Intranet', label: 'x', dueDate: '2027-02-01' }],
        alerts: [
          { apprenticeId: 'a', reason: 'FULL_LOAD', projectId: null, projectName: null, date: null, calendarEventType: null },
          { apprenticeId: 'b', reason: 'FULL_LOAD', projectId: null, projectName: null, date: null, calendarEventType: null },
        ],
        alertsFrom: '2027-02-17',
        alertsTo: '2027-05-18',
      });
    }
    return path in routes ? Response.json(routes[path]) : new Response(null, { status: 404 });
  });
  vi.stubGlobal('fetch', fetchMock);
  return fetchMock;
}

function renderHome(roles: Role[]) {
  const queryClient = new QueryClient({ defaultOptions: { queries: { retry: false } } });
  return render(
    <ThemeProvider theme={theme}>
      <AuthContext.Provider value={authFor(roles)}>
        <QueryClientProvider client={queryClient}>
          <MemoryRouter>
            <HomePage />
          </MemoryRouter>
        </QueryClientProvider>
      </AuthContext.Provider>
    </ThemeProvider>,
  );
}

beforeEach(() => {
  vi.stubEnv('VITE_API_BASE_URL', 'http://gateway.test/api');
  vi.useFakeTimers({ toFake: ['Date'] });
  vi.setSystemTime(new Date(2027, 1, 17, 9, 0));
});

afterEach(() => {
  vi.useRealTimers();
  vi.unstubAllGlobals();
  vi.unstubAllEnvs();
});

describe('HomePage (U05)', () => {
  it('shows an apprentice their week', async () => {
    stubGateway();
    renderHome(['APPRENTICE']);

    const week = await screen.findByRole('list', { name: 'Ma semaine' });
    expect(within(week).getAllByRole('listitem')).toHaveLength(1);
    expect(within(week).getByText('École')).toBeInTheDocument();
    expect(screen.getByRole('heading', { name: 'Ma semaine du 15 février 2027' })).toBeInTheDocument();
  });

  it('shows a project manager the late and close milestones of their own projects', async () => {
    stubGateway();
    renderHome(['PROJECT_MANAGER']);

    const list = await screen.findByRole('list', { name: 'Mes jalons' });
    const items = within(list).getAllByRole('listitem');
    expect(items.map((item) => within(item).getByText(/Maquettes|Recette/).textContent)).toEqual([
      'Maquettes',
      'Recette',
    ]);
    expect(within(items[0]).getByText('En retard')).toBeInTheDocument();
    expect(within(items[1]).queryByText('En retard')).not.toBeInTheDocument();
  });

  it('shows a master the apprentices they supervise', async () => {
    stubGateway();
    renderHome(['MASTER']);

    const list = await screen.findByRole('list', { name: 'Mes apprentis' });
    expect(within(list).getByRole('link', { name: 'Antoine Apprenti' })).toHaveAttribute('href', '/apprentis/ap-2');
    expect(within(list).queryByText('Bérénice Autre')).not.toBeInTheDocument();
  });

  it('shows HR the alerts of the coming months with a link to the dashboard', async () => {
    stubGateway();
    renderHome(['HR']);

    expect(await screen.findByText('2 alertes de surcharge')).toBeInTheDocument();
    expect(screen.getByText('0 conflits de calendrier')).toBeInTheDocument();
    expect(screen.getByText('1 jalon en retard')).toBeInTheDocument();
    expect(screen.getByRole('link', { name: 'Ouvrir le tableau de bord' })).toHaveAttribute('href', '/tableau-de-bord');
  });

  it('gives a user with several roles the blocks of each', async () => {
    stubGateway();
    renderHome(['MASTER', 'PROJECT_MANAGER']);

    expect(await screen.findByRole('region', { name: 'Mes apprentis' })).toBeInTheDocument();
    expect(screen.getByRole('region', { name: 'Mes jalons proches ou en retard' })).toBeInTheDocument();
    expect(screen.queryByRole('region', { name: 'Alertes' })).not.toBeInTheDocument();
  });

  it('keeps the plain welcome for a role with no block yet', () => {
    const fetchMock = stubGateway();
    renderHome(['COLLABORATOR']);

    expect(screen.getByText('Choisissez une rubrique dans le menu pour commencer.')).toBeInTheDocument();
    expect(fetchMock).not.toHaveBeenCalled();
  });
});
