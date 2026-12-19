import { ThemeProvider } from '@mui/material';
import { QueryClient, QueryClientProvider } from '@tanstack/react-query';
import { render, screen, waitFor, within } from '@testing-library/react';
import { MemoryRouter, Route, Routes } from 'react-router';
import { afterEach, beforeEach, describe, expect, it, vi } from 'vitest';
import { AuthContext, type AuthState } from '../services/auth/AuthContext';
import { theme } from '../theme/theme';
import type { ApprenticeFile, ApprenticeSummary, CalendarPeriod } from '../types/apprentice';
import type { Role } from '../types/role';
import { ApprenticeRoutePage } from './ApprenticeRoutePage';
import { ApprenticesRoutePage } from './ApprenticesRoutePage';

const MASTER_ID = 'master-001';
const APPRENTICE_ID = '5a1e0000-0000-4000-8000-000000000001';
const OTHER_ID = '5a1e0000-0000-4000-8000-000000000002';

const FILE: ApprenticeFile = {
  id: APPRENTICE_ID,
  name: 'Antoine Apprenti',
  schoolId: 'school-1',
  masterId: MASTER_ID,
  archived: false,
  skills: ['Gestion de projet'],
  technologies: ['Java', 'React'],
};

const PERIODS: CalendarPeriod[] = [
  { id: 'p2', type: 'COMPANY', start: '2027-01-11', end: '2027-01-29' },
  { id: 'p1', type: 'CLASS', start: '2027-01-04', end: '2027-01-08' },
  { id: 'p3', type: 'EXAM', start: '2027-02-01', end: '2027-02-01' },
];

const APPRENTICES: ApprenticeSummary[] = [
  { id: APPRENTICE_ID, name: 'Antoine Apprenti', schoolId: 'school-1', masterId: MASTER_ID },
  { id: OTHER_ID, name: 'Bérénice Autre', schoolId: 'school-1', masterId: 'master-002' },
];

function authFor(roles: Role[]): AuthState {
  return {
    isInitialized: true,
    error: null,
    isAuthenticated: true,
    roles,
    userId: MASTER_ID,
    userName: 'Marc Maître',
    login: async () => undefined,
    logout: async () => undefined,
    getAccessToken: async () => 'token-1',
    handleUnauthorized: () => undefined,
  };
}

const forbidden = () => Response.json({ detail: 'Forbidden' }, { status: 403 });

type Gateway = (url: string) => Response;

const defaultGateway: Gateway = (url) => {
  if (url.includes('/employes?')) {
    return Response.json([{ userId: MASTER_ID, firstName: 'Marc', lastName: 'Maître' }]);
  }
  if (url.includes(OTHER_ID)) {
    return forbidden();
  }
  if (url.endsWith('/calendrier')) {
    return Response.json(PERIODS);
  }
  if (url.endsWith('/apprentis')) {
    return Response.json(APPRENTICES);
  }
  return Response.json(FILE);
};

function stubGateway(gateway: Gateway = defaultGateway) {
  const fetchMock = vi.fn(async (input: RequestInfo | URL) => gateway(String(input)));
  vi.stubGlobal('fetch', fetchMock);
  return fetchMock;
}

function renderAt(path: string, roles: Role[] = ['MASTER']) {
  const queryClient = new QueryClient({ defaultOptions: { queries: { retry: false } } });
  return render(
    <ThemeProvider theme={theme}>
      <AuthContext.Provider value={authFor(roles)}>
        <QueryClientProvider client={queryClient}>
          <MemoryRouter initialEntries={[path]}>
            <Routes>
              <Route path="/apprentis" element={<ApprenticesRoutePage />} />
              <Route path="/apprentis/:id" element={<ApprenticeRoutePage />} />
            </Routes>
          </MemoryRouter>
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

describe('apprentice file (M01)', () => {
  it('shows the master the file and the calendar of an apprentice they supervise', async () => {
    const fetchMock = stubGateway();
    renderAt(`/apprentis/${APPRENTICE_ID}`);

    expect(await screen.findByRole('heading', { name: 'Antoine Apprenti' })).toBeInTheDocument();
    expect(await screen.findByText('Marc Maître')).toBeInTheDocument();
    expect(screen.getByText('Java')).toBeInTheDocument();
    expect(screen.getByText('Gestion de projet')).toBeInTheDocument();

    const calendar = await screen.findByRole('list', { name: 'Calendrier d’alternance' });
    const periods = within(calendar).getAllByRole('listitem');
    expect(periods.map((item) => item.textContent)).toEqual([
      'ÉcoleDu 4 janvier 2027 au 8 janvier 2027',
      'EntrepriseDu 11 janvier 2027 au 29 janvier 2027',
      'ExamenDu 1 février 2027 au 1 février 2027',
    ]);
    expect(fetchMock).toHaveBeenCalledWith(
      `http://gateway.test/api/apprentis/${APPRENTICE_ID}/calendrier`,
      expect.anything(),
    );
  });

  it('tells a master they cannot open an apprentice they do not supervise', async () => {
    stubGateway();
    renderAt(`/apprentis/${OTHER_ID}`);

    expect(await screen.findByText('Vous n’avez pas accès à cette fiche.')).toBeInTheDocument();
  });

  it('shows the file to HR as well', async () => {
    stubGateway();
    renderAt(`/apprentis/${APPRENTICE_ID}`, ['HR']);

    expect(await screen.findByRole('heading', { name: 'Antoine Apprenti' })).toBeInTheDocument();
  });

  it('says so when the calendar has no period yet', async () => {
    stubGateway((url) => (url.endsWith('/calendrier') ? Response.json([]) : defaultGateway(url)));
    renderAt(`/apprentis/${APPRENTICE_ID}`);

    expect(await screen.findByText('Aucune période n’est encore saisie.')).toBeInTheDocument();
  });

  it('keeps the file readable when the calendar cannot be loaded', async () => {
    stubGateway((url) =>
      url.endsWith('/calendrier') ? new Response('', { status: 503 }) : defaultGateway(url),
    );
    renderAt(`/apprentis/${APPRENTICE_ID}`);

    expect(
      await screen.findByText('Impossible de charger ce calendrier. Réessayez dans quelques instants.'),
    ).toBeInTheDocument();
    expect(screen.getByRole('heading', { name: 'Antoine Apprenti' })).toBeInTheDocument();
  });
});

describe('master’s apprentices list (M01)', () => {
  it('lists only the apprentices the master supervises, with a link to their file', async () => {
    stubGateway();
    renderAt('/apprentis');

    const list = await screen.findByRole('list', { name: 'Mes apprentis' });
    const link = within(list).getByRole('link', { name: 'Antoine Apprenti' });
    expect(link).toHaveAttribute('href', `/apprentis/${APPRENTICE_ID}`);
    expect(within(list).queryByText('Bérénice Autre')).not.toBeInTheDocument();
  });

  it('says so when the master supervises nobody', async () => {
    stubGateway((url) => (url.endsWith('/apprentis') ? Response.json([APPRENTICES[1]]) : defaultGateway(url)));
    renderAt('/apprentis');

    expect(await screen.findByText('Vous n’encadrez aucun apprenti pour le moment.')).toBeInTheDocument();
  });

  it('keeps the placeholder for HR until their table is delivered', async () => {
    const fetchMock = stubGateway();
    renderAt('/apprentis', ['HR']);

    expect(screen.getByRole('heading', { name: 'Apprentis' })).toBeInTheDocument();
    await waitFor(() => expect(fetchMock).not.toHaveBeenCalled());
  });
});
