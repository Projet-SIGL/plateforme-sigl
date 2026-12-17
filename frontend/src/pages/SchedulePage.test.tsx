import { ThemeProvider } from '@mui/material';
import { QueryClient, QueryClientProvider } from '@tanstack/react-query';
import { fireEvent, render, screen, waitFor } from '@testing-library/react';
import { afterEach, beforeEach, describe, expect, it, vi } from 'vitest';
import { AuthContext, type AuthState } from '../services/auth/AuthContext';
import { theme } from '../theme/theme';
import type { CalendarPeriod } from '../types/calendar';
import { SchedulePage } from './SchedulePage';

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

const ME = { id: 'ap-01', name: 'Alice', schoolId: 'eco-01', masterId: 'ma-01' };

// RT-37: exams from 20 to 21 May overlapping a company period.
const PERIODS: CalendarPeriod[] = [
  { id: 'p-1', type: 'COMPANY', start: '2027-05-17', end: '2027-05-28' },
  { id: 'p-2', type: 'EXAM', start: '2027-05-20', end: '2027-05-21' },
];

type Route = (url: URL) => Response;

function stubGateway(route: Route) {
  const fetchMock = vi.fn(async (input: RequestInfo | URL) => route(new URL(String(input))));
  vi.stubGlobal('fetch', fetchMock);
  return fetchMock;
}

function calendarCalls(fetchMock: ReturnType<typeof stubGateway>): URL[] {
  return fetchMock.mock.calls
    .map(([input]) => new URL(String(input)))
    .filter((url) => url.pathname.endsWith('/calendrier'));
}

function renderPage() {
  const queryClient = new QueryClient({ defaultOptions: { queries: { retry: false } } });
  return render(
    <ThemeProvider theme={theme}>
      <AuthContext.Provider value={auth}>
        <QueryClientProvider client={queryClient}>
          <SchedulePage initialDate="2027-05-19" />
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

describe('SchedulePage', () => {
  it('shows the classes, exams and company periods of the week (RT-37)', async () => {
    const fetchMock = stubGateway((url) =>
      url.pathname === '/api/apprentis/moi' ? Response.json(ME) : Response.json(PERIODS),
    );

    renderPage();

    expect(screen.getByRole('heading', { level: 1, name: 'Mon emploi du temps' })).toBeInTheDocument();
    expect(await screen.findByText('Examen')).toBeInTheDocument();
    expect(screen.getByText('Période en entreprise')).toBeInTheDocument();
    // Week view, Monday first: 17 to 23 May 2027.
    const [call] = calendarCalls(fetchMock);
    expect(call.pathname).toBe('/api/apprentis/ap-01/calendrier');
    expect(call.searchParams.get('debut')).toBe('2027-05-17');
    expect(call.searchParams.get('fin')).toBe('2027-05-23');
  });

  it('switches to the month view and loads the whole month grid', async () => {
    const fetchMock = stubGateway((url) =>
      url.pathname === '/api/apprentis/moi' ? Response.json(ME) : Response.json(PERIODS),
    );
    renderPage();
    await screen.findByText('Examen');

    fireEvent.click(screen.getByRole('button', { name: 'Mois' }));

    await waitFor(() => {
      const last = calendarCalls(fetchMock).at(-1);
      // The May 2027 grid runs from Monday 26 April to Sunday 6 June.
      expect(last?.searchParams.get('debut')).toBe('2027-04-26');
      expect(last?.searchParams.get('fin')).toBe('2027-06-06');
    });
  });

  it('explains when no apprentice file is linked to the account', async () => {
    stubGateway(() => new Response(null, { status: 404 }));

    renderPage();

    expect(await screen.findByText(/Aucun dossier d’apprenti/)).toBeInTheDocument();
  });

  it('reports a refused calendar without showing any period', async () => {
    stubGateway((url) =>
      url.pathname === '/api/apprentis/moi' ? Response.json(ME) : new Response(null, { status: 403 }),
    );

    renderPage();

    expect(await screen.findByText(/Impossible de charger votre emploi du temps/)).toBeInTheDocument();
    expect(screen.queryByText('Examen')).not.toBeInTheDocument();
  });
});
