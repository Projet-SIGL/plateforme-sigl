import { ThemeProvider } from '@mui/material';
import { QueryClient, QueryClientProvider } from '@tanstack/react-query';
import { render, screen, within } from '@testing-library/react';
import { afterEach, beforeEach, describe, expect, it, vi } from 'vitest';
import { AuthContext, type AuthState } from '../services/auth/AuthContext';
import { theme } from '../theme/theme';
import type { EmployeeName } from '../types/employee';
import type { ProjectDetails } from '../types/project';
import { ProjectPage } from './ProjectPage';

const auth: AuthState = {
  isInitialized: true,
  error: null,
  isAuthenticated: true,
  roles: ['APPRENTICE'],
  userId: undefined,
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

/** Sorted by last name, as the Apprentis service sends them; col-003 has no account any more. */
const NAMES: EmployeeName[] = [
  { userId: 'ap-001', firstName: 'Antoine', lastName: 'Apprenti' },
  { userId: 'pm-001', firstName: 'Camille', lastName: 'Chef' },
  { userId: 'col-002', firstName: 'Colin', lastName: 'Collaborateur' },
];

type Route = (url: string) => Response | Promise<Response>;

/** Answers the project call and the name lookup; each test may replace either one. */
function stubGateway(project: Route = () => Response.json(DETAILS), names: Route = () => Response.json(NAMES)) {
  const fetchMock = vi.fn(async (input: RequestInfo | URL) => {
    const url = String(input);
    return url.includes('/employes?') ? names(url) : project(url);
  });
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
    const fetchMock = stubGateway();

    renderPage();

    await screen.findByRole('heading', { level: 1, name: 'Refonte du portail RH' });
    const [url, init] = fetchMock.mock.calls[0] as unknown as [string, RequestInit];
    expect(url).toBe(`http://gateway.test/api/projets/${PROJECT_ID}`);
    expect(new Headers(init.headers).get('Authorization')).toBe('Bearer token-1');
  });

  it('reads the manager and every member name in one call, each id once', async () => {
    const fetchMock = stubGateway();

    renderPage();

    await screen.findByText('Camille Chef');
    expect(fetchMock).toHaveBeenCalledTimes(2);
    const [url, init] = fetchMock.mock.calls[1] as unknown as [string, RequestInit];
    expect(url).toBe('http://gateway.test/api/employes?userIds=ap-001,col-002,col-003,pm-001');
    expect(new Headers(init.headers).get('Authorization')).toBe('Bearer token-1');
  });

  it('shows the project header, manager, teams with members and milestones', async () => {
    stubGateway();

    renderPage();

    await screen.findByRole('heading', { level: 1, name: 'Refonte du portail RH' });
    expect(screen.getByText('Restreint')).toBeInTheDocument();
    expect(screen.getByText('En cours')).toBeInTheDocument();
    expect(screen.getByText(/du 4 janvier 2027 au 30 juin 2027/)).toBeInTheDocument();

    const manager = screen.getByRole('region', { name: 'Chef de projet' });
    expect(await within(manager).findByText('Camille Chef')).toBeInTheDocument();

    const teams = screen.getByRole('region', { name: 'Équipes' });
    expect(within(teams).getAllByRole('heading', { level: 3 }).map((h) => h.textContent)).toEqual(['Front', 'Back']);
    expect(within(teams).getByText('2 membres')).toBeInTheDocument();
    expect(within(teams).getByText('1 membre')).toBeInTheDocument();
    const front = within(teams).getByRole('list', { name: 'Membres de Front' });
    expect(within(front).getAllByRole('listitem').map((item) => item.textContent)).toEqual([
      'Antoine Apprenti',
      'Colin Collaborateur',
    ]);
    const back = within(teams).getByRole('list', { name: 'Membres de Back' });
    expect(within(back).getAllByRole('listitem').map((item) => item.textContent)).toEqual(['1 compte introuvable']);
    expect(screen.queryByText(/pm-001|ap-001|col-00/)).not.toBeInTheDocument();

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

  it('keeps the member counts and hides every id when the names cannot be loaded', async () => {
    stubGateway(undefined, () => new Response(null, { status: 503 }));

    renderPage();

    expect(await screen.findByText(/Les noms des membres n’ont pas pu être chargés/)).toBeInTheDocument();
    expect(screen.getByText('Nom indisponible')).toBeInTheDocument();
    expect(screen.getByText('2 membres')).toBeInTheDocument();
    expect(screen.queryByRole('list', { name: /Membres de/ })).not.toBeInTheDocument();
    expect(screen.queryByText(/pm-001|ap-001|col-00/)).not.toBeInTheDocument();
  });

  it('tells a deleted manager account apart from a failed lookup', async () => {
    stubGateway(undefined, () => Response.json(NAMES.filter((n) => n.userId !== 'pm-001')));

    renderPage();

    const manager = await screen.findByRole('region', { name: 'Chef de projet' });
    expect(await within(manager).findByText('Compte introuvable')).toBeInTheDocument();
    expect(screen.queryByText('Nom indisponible')).not.toBeInTheDocument();
  });

  it('shows placeholders while the names load', async () => {
    stubGateway(undefined, () => new Promise<Response>(() => undefined));

    renderPage();

    expect(await screen.findByLabelText('Chargement du chef de projet')).toBeInTheDocument();
    expect(screen.getByLabelText('Chargement des membres de Front')).toBeInTheDocument();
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
    stubGateway();

    renderPage();

    expect(screen.getByLabelText('Chargement du projet')).toBeInTheDocument();
  });
});
