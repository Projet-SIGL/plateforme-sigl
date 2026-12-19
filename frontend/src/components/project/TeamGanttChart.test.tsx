import { ThemeProvider } from '@mui/material';
import { QueryClient, QueryClientProvider } from '@tanstack/react-query';
import { render, screen, waitFor, within } from '@testing-library/react';
import { afterEach, beforeEach, describe, expect, it, vi } from 'vitest';
import { AuthContext, type AuthState } from '../../services/auth/AuthContext';
import { theme } from '../../theme/theme';
import type { TeamGantt } from '../../types/gantt';
import { TeamGanttChart } from './TeamGanttChart';

const auth: AuthState = {
  isInitialized: true,
  error: null,
  isAuthenticated: true,
  roles: ['PROJECT_MANAGER'],
  userName: 'Camille Chef',
  login: async () => undefined,
  logout: async () => undefined,
  getAccessToken: async () => 'token-1',
  handleUnauthorized: () => undefined,
};

const GANTT: TeamGantt = {
  projectId: 'pr-1',
  from: '2027-01-01',
  to: '2027-04-10',
  members: [
    {
      userId: 'ap-1',
      assignments: [
        {
          assignmentId: 'as-1',
          role: 'Développeur',
          assignmentRate: 70,
          status: 'VALIDATED',
          startDate: '2027-01-01',
          endDate: '2027-04-10',
        },
      ],
      overloads: [{ start: '2027-03-01', end: '2027-03-31', totalRate: 110 }],
    },
    { userId: 'col-1', assignments: [], overloads: [] },
  ],
};

function stubGateway(gantt: () => Response = () => Response.json(GANTT)) {
  const fetchMock = vi.fn(async (input: RequestInfo | URL) =>
    String(input).includes('/employes?')
      ? Response.json([{ userId: 'ap-1', firstName: 'Antoine', lastName: 'Apprenti' }])
      : gantt(),
  );
  vi.stubGlobal('fetch', fetchMock);
  return fetchMock;
}

function renderChart() {
  const queryClient = new QueryClient({ defaultOptions: { queries: { retry: false } } });
  return render(
    <ThemeProvider theme={theme}>
      <AuthContext.Provider value={auth}>
        <QueryClientProvider client={queryClient}>
          <TeamGanttChart projectId="pr-1" />
        </QueryClientProvider>
      </AuthContext.Provider>
    </ThemeProvider>,
  );
}

beforeEach(() => {
  vi.stubEnv('VITE_API_BASE_URL', 'http://gateway.test/api');
});

afterEach(() => {
  vi.unstubAllGlobals();
  vi.unstubAllEnvs();
});

describe('TeamGanttChart (C15)', () => {
  it('draws a line per member with their assignment bars and overloads', async () => {
    const fetchMock = stubGateway();
    renderChart();

    const rows = await screen.findByRole('list', { name: 'Charge de l’équipe' });
    const antoine = await within(rows).findByRole('listitem', { name: 'Antoine Apprenti' });
    const bar = within(antoine).getByRole('img', {
      name: 'Développeur, 70 %, validée, du 1 janvier 2027 au 10 avril 2027',
    });
    expect(bar).toHaveStyle({ left: '0%', width: '100%' });
    expect(
      within(antoine).getByRole('img', { name: 'Surcharge à 110 % du 1 mars 2027 au 31 mars 2027' }),
    ).toBeInTheDocument();
    expect(within(rows).getByRole('listitem', { name: 'Membre' })).toBeInTheDocument();
    expect(screen.getByText('1 membre est en surcharge sur la période.')).toBeInTheDocument();
    expect(fetchMock).toHaveBeenCalledWith('http://gateway.test/api/projets/pr-1/charge', expect.anything());
  });

  it('shows nothing to a project manager of another project', async () => {
    const fetchMock = stubGateway(() => Response.json({ detail: 'Forbidden' }, { status: 403 }));
    const { container } = renderChart();

    await waitFor(() => expect(fetchMock).toHaveBeenCalled());
    await waitFor(() => expect(container).toBeEmptyDOMElement());
  });

  it('says so when nobody works on the project yet', async () => {
    stubGateway(() => Response.json({ ...GANTT, members: [] }));
    renderChart();

    expect(await screen.findByText('Aucun membre ni apprenti affecté pour le moment.')).toBeInTheDocument();
  });

  it('shows an error when the chart cannot be loaded', async () => {
    stubGateway(() => new Response('', { status: 503 }));
    renderChart();

    expect(
      await screen.findByText('Impossible de charger la charge de l’équipe. Réessayez dans quelques instants.'),
    ).toBeInTheDocument();
  });
});
