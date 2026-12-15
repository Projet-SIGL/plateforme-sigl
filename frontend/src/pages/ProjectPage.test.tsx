import { ThemeProvider } from '@mui/material';
import { QueryClient, QueryClientProvider } from '@tanstack/react-query';
import { render, screen, within } from '@testing-library/react';
import { afterEach, beforeEach, describe, expect, it, vi } from 'vitest';
import { AuthContext, type AuthState } from '../services/auth/AuthContext';
import { theme } from '../theme/theme';
import type { ProjectDetails } from '../types/project';
import { ProjectPage } from './ProjectPage';

const auth: AuthState = {
  isInitialized: true,
  error: null,
  isAuthenticated: true,
  roles: ['APPRENTICE'],
  userName: 'Demo Apprentice',
  login: async () => undefined,
  logout: async () => undefined,
  getAccessToken: async () => 'token-1',
  handleUnauthorized: () => undefined,
};

const PROJECT_ID = '7f3c2a10-0000-4000-8000-000000000001';

const DETAILS: ProjectDetails = {
  project: {
    id: PROJECT_ID,
    name: 'Refonte du portail RH',
    description: 'Nouveau portail pour les demandes de congés.',
    client: 'Direction RH',
    startDate: '2027-01-04',
    endDate: '2027-06-30',
    visibilityLevel: 'RESTRICTED',
    status: 'IN_PROGRESS',
    projectManagerId: 'pm-001',
  },
  teams: [
    { id: 'team-1', name: 'Front', memberIds: ['ap-001', 'col-002'] },
    { id: 'team-2', name: 'Back', memberIds: ['col-003'] },
  ],
  milestones: [
    { id: 'ms-1', label: 'Maquettes validées', dueDate: '2027-02-01', reachedAt: '2027-01-29' },
    { id: 'ms-2', label: 'Mise en recette', dueDate: '2027-04-15', reachedAt: null },
  ],
};

function stubGateway(response: () => Response) {
  const fetchMock = vi.fn(async () => response());
  vi.stubGlobal('fetch', fetchMock);
  return fetchMock;
}

function renderPage() {
  const queryClient = new QueryClient({ defaultOptions: { queries: { retry: false } } });
  return render(
    <ThemeProvider theme={theme}>
      <AuthContext.Provider value={auth}>
        <QueryClientProvider client={queryClient}>
          <ProjectPage projectId={PROJECT_ID} />
        </QueryClientProvider>
      </AuthContext.Provider>
    </ThemeProvider>,
  );
}

beforeEach(() => {
  vi.stubEnv('VITE_API_BASE_URL', 'http://gateway.test/api');
});

afterEach(() => {
  vi.unstubAllEnvs();
  vi.unstubAllGlobals();
});

describe('ProjectPage', () => {
  it('loads the project through the gateway with the user token', async () => {
    const fetchMock = stubGateway(() => Response.json(DETAILS));

    renderPage();

    await screen.findByRole('heading', { level: 1, name: 'Refonte du portail RH' });
    expect(fetchMock).toHaveBeenCalledTimes(1);
    const [url, init] = fetchMock.mock.calls[0] as unknown as [string, RequestInit];
    expect(url).toBe(`http://gateway.test/api/projets/${PROJECT_ID}`);
    expect(new Headers(init.headers).get('Authorization')).toBe('Bearer token-1');
  });

  it('shows the project header, manager, teams with members and milestones', async () => {
    stubGateway(() => Response.json(DETAILS));

    renderPage();

    await screen.findByRole('heading', { level: 1, name: 'Refonte du portail RH' });
    expect(screen.getByText('Restreint')).toBeInTheDocument();
    expect(screen.getByText('En cours')).toBeInTheDocument();
    expect(screen.getByText(/du 4 janvier 2027 au 30 juin 2027/)).toBeInTheDocument();

    const manager = screen.getByRole('region', { name: 'Chef de projet' });
    expect(within(manager).getByText('Identifiant du compte : pm-001')).toBeInTheDocument();

    const teams = screen.getByRole('region', { name: 'Équipes' });
    expect(within(teams).getAllByRole('listitem').map((item) => item.textContent)).toEqual([
      'Front2 membres',
      'Back1 membre',
    ]);

    const milestones = screen.getByRole('region', { name: 'Jalons' });
    const items = within(milestones).getAllByRole('listitem');
    expect(items.map((item) => item.textContent)).toEqual([
      'Maquettes validéesAtteint le 29 janvier 2027 (prévu le 1 février 2027)',
      'Mise en recettePrévu le 15 avril 2027',
    ]);
  });

  it('says so when the project has no team and no milestone yet', async () => {
    stubGateway(() => Response.json({ ...DETAILS, teams: [], milestones: [] }));

    renderPage();

    expect(await screen.findByText('Aucune équipe pour le moment.')).toBeInTheDocument();
    expect(screen.getByText('Aucun jalon pour le moment.')).toBeInTheDocument();
  });

  it('refuses access without showing any project data when the service answers 403 (R7, R8)', async () => {
    stubGateway(() =>
      Response.json({ status: 403, detail: 'You do not have access to this project' }, { status: 403 }),
    );

    renderPage();

    expect(await screen.findByText('Vous n’avez pas accès à ce projet.')).toBeInTheDocument();
    expect(screen.queryByRole('region')).not.toBeInTheDocument();
  });

  it.each([400, 404])('gives the same access message for a %i, which a retry cannot fix', async (status) => {
    stubGateway(() => new Response(null, { status }));

    renderPage();

    expect(await screen.findByText('Vous n’avez pas accès à ce projet.')).toBeInTheDocument();
  });

  it('reports an unavailable service with a different message', async () => {
    stubGateway(() => new Response(null, { status: 503 }));

    renderPage();

    expect(await screen.findByText(/Impossible de charger ce projet/)).toBeInTheDocument();
  });

  it('shows a progress indicator while the project loads', () => {
    stubGateway(() => Response.json(DETAILS));

    renderPage();

    expect(screen.getByLabelText('Chargement du projet')).toBeInTheDocument();
  });
});
