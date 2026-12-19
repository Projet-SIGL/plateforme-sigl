import { ThemeProvider } from '@mui/material';
import { QueryClient, QueryClientProvider } from '@tanstack/react-query';
import { fireEvent, render, screen, waitFor, within } from '@testing-library/react';
import { MemoryRouter } from 'react-router';
import { afterEach, beforeEach, describe, expect, it, vi } from 'vitest';
import { AuthContext, type AuthState } from '../services/auth/AuthContext';
import { theme } from '../theme/theme';
import type { Portfolio } from '../types/dashboard';
import { DashboardPage } from './DashboardPage';

const auth: AuthState = {
  isInitialized: true,
  error: null,
  isAuthenticated: true,
  roles: ['MANAGEMENT'],
  userId: undefined,
  userName: 'Diane Direction',
  login: async () => undefined,
  logout: async () => undefined,
  getAccessToken: async () => 'token-1',
  handleUnauthorized: () => undefined,
};

const PORTFOLIO: Portfolio = {
  projectsByStatus: { DRAFT: 1, IN_PROGRESS: 4, SUSPENDED: 0, CLOSED: 2, ARCHIVED: 0 },
  lateMilestones: [
    { milestoneId: 'ms-1', projectId: 'pr-1', projectName: 'Intranet', label: 'Maquettes', dueDate: '2027-02-01' },
  ],
  alerts: [
    { apprenticeId: 'ap-1', reason: 'FULL_LOAD', projectId: null, projectName: null, date: null, calendarEventType: null },
    {
      apprenticeId: 'ap-2',
      reason: 'SCHEDULE_CONFLICT',
      projectId: 'pr-1',
      projectName: 'Intranet',
      date: '2027-03-03',
      calendarEventType: 'EXAM',
    },
  ],
  alertsFrom: '2027-02-15',
  alertsTo: '2027-05-16',
};

function stubGateway(portfolio: () => Response = () => Response.json(PORTFOLIO)) {
  const fetchMock = vi.fn(async (input: RequestInfo | URL) => {
    const url = String(input);
    if (url.includes('/employes?')) {
      return Response.json([{ userId: 'ap-1', firstName: 'Antoine', lastName: 'Apprenti' }]);
    }
    return portfolio();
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
          <MemoryRouter>
            <DashboardPage />
          </MemoryRouter>
        </QueryClientProvider>
      </AuthContext.Provider>
    </ThemeProvider>,
  );
}

beforeEach(() => {
  vi.stubEnv('VITE_API_BASE_URL', 'http://gateway.test/api');
  vi.useFakeTimers({ toFake: ['Date'] });
  vi.setSystemTime(new Date(2027, 1, 15, 9, 0));
});

afterEach(() => {
  vi.useRealTimers();
  vi.unstubAllGlobals();
  vi.unstubAllEnvs();
});

describe('DashboardPage (L04)', () => {
  it('shows the projects per status, the late milestones and the alerts', async () => {
    const fetchMock = stubGateway();
    renderPage();

    expect(await screen.findByText('Maquettes')).toBeInTheDocument();
    expect(screen.getByText('En cours').nextSibling).toHaveTextContent('4');
    expect(screen.getByText('Clôturés').nextSibling).toHaveTextContent('2');
    expect(screen.getByRole('link', { name: 'Intranet' })).toHaveAttribute('href', '/projets/pr-1');

    const alerts = screen.getByRole('list', { name: 'Alertes' });
    expect(await within(alerts).findByText('Antoine Apprenti')).toBeInTheDocument();
    expect(within(alerts).getByText(/Charge de 100 %/)).toBeInTheDocument();
    expect(within(alerts).getByText(/Jalon pendant l’école ou un examen le 3 mars 2027 \(Intranet\)/)).toBeInTheDocument();
    // An apprentice whose name is unknown keeps a neutral label.
    expect(within(alerts).getByText('Apprenti')).toBeInTheDocument();

    expect(fetchMock).toHaveBeenCalledWith(
      'http://gateway.test/api/projets/portefeuille?debut=2027-02-15&fin=2027-05-16',
      expect.anything(),
    );
  });

  it('reloads the indicators when the period changes, but not for a reversed period', async () => {
    const fetchMock = stubGateway();
    renderPage();
    await screen.findByText('Maquettes');

    fireEvent.change(screen.getByLabelText('Au'), { target: { value: '2027-01-01' } });
    expect(screen.getByText('La fin doit suivre le début.')).toBeInTheDocument();

    fireEvent.change(screen.getByLabelText('Au'), { target: { value: '2027-03-31' } });
    await waitFor(() =>
      expect(fetchMock).toHaveBeenCalledWith(
        'http://gateway.test/api/projets/portefeuille?debut=2027-02-15&fin=2027-03-31',
        expect.anything(),
      ),
    );
    expect(fetchMock.mock.calls.some(([url]) => String(url).includes('fin=2027-01-01'))).toBe(false);
  });

  it('says when there is nothing late and no alert', async () => {
    stubGateway(() => Response.json({ ...PORTFOLIO, lateMilestones: [], alerts: [] }));
    renderPage();

    expect(await screen.findByText('Aucun jalon en retard.')).toBeInTheDocument();
    expect(screen.getByText('Aucune alerte sur la période.')).toBeInTheDocument();
  });

  it('shows an error when the portfolio cannot be loaded', async () => {
    stubGateway(() => new Response('', { status: 503 }));
    renderPage();

    expect(
      await screen.findByText('Impossible de charger le tableau de bord. Réessayez dans quelques instants.'),
    ).toBeInTheDocument();
  });
});
