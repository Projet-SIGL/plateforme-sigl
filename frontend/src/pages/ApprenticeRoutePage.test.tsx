import { ThemeProvider } from '@mui/material';
import { QueryClient, QueryClientProvider } from '@tanstack/react-query';
import { fireEvent, render, screen, waitFor } from '@testing-library/react';
import { MemoryRouter, Route, Routes } from 'react-router';
import { afterEach, beforeEach, describe, expect, it, vi } from 'vitest';
import { AuthContext, type AuthState } from '../services/auth/AuthContext';
import { theme } from '../theme/theme';
import type { ApprenticeProfile } from '../types/apprentice';
import type { Role } from '../types/role';
import { ApprenticeRoutePage } from './ApprenticeRoutePage';

const APPRENTICE_ID = '5a1e0000-0000-4000-8000-000000000001';

const PROFILE: ApprenticeProfile = {
  apprenticeId: APPRENTICE_ID,
  skills: ['Gestion de projet'],
  technologies: ['Java', 'React'],
};

function authFor(roles: Role[]): AuthState {
  return {
    isInitialized: true,
    error: null,
    isAuthenticated: true,
    roles,
    userId: undefined,
    userName: 'Demo Apprentice',
    login: async () => undefined,
    logout: async () => undefined,
    getAccessToken: async () => 'token-1',
    handleUnauthorized: () => undefined,
  };
}

type Gateway = (url: string, init?: RequestInit) => Response | Promise<Response>;

const defaultGateway: Gateway = (url, init) => {
  if (url.endsWith('/apprentis/moi')) {
    return Response.json({ id: APPRENTICE_ID, name: 'Antoine Apprenti', schoolId: null, masterId: null });
  }
  if (init?.method === 'PATCH') {
    return Response.json({ ...PROFILE, ...(JSON.parse(String(init.body)) as object) });
  }
  return Response.json(PROFILE);
};

function stubGateway(gateway: Gateway = defaultGateway) {
  const fetchMock = vi.fn(async (input: RequestInfo | URL, init?: RequestInit) => gateway(String(input), init));
  vi.stubGlobal('fetch', fetchMock);
  return fetchMock;
}

/** Types a label in a chip field and presses Enter, as a user adds a skill. */
function addLabel(field: HTMLElement, text: string) {
  fireEvent.change(field, { target: { value: text } });
  fireEvent.keyDown(field, { key: 'Enter' });
}

function renderAt(path: string, roles: Role[] = ['APPRENTICE']) {
  const queryClient = new QueryClient({ defaultOptions: { queries: { retry: false } } });
  return render(
    <ThemeProvider theme={theme}>
      <AuthContext.Provider value={authFor(roles)}>
        <QueryClientProvider client={queryClient}>
          <MemoryRouter initialEntries={[path]}>
            <Routes>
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

describe('ApprenticeRoutePage', () => {
  it('finds the apprentice behind /apprentis/moi and shows their profile', async () => {
    const fetchMock = stubGateway();
    renderAt('/apprentis/moi');

    expect(await screen.findByText('Java')).toBeInTheDocument();
    expect(screen.getByText('React')).toBeInTheDocument();
    expect(screen.getByText('Gestion de projet')).toBeInTheDocument();
    expect(fetchMock).toHaveBeenCalledWith(
      `http://gateway.test/api/apprentis/${APPRENTICE_ID}/profil`,
      expect.anything(),
    );
    expect(screen.getByRole('button', { name: 'Enregistrer' })).toBeDisabled();
  });

  it('saves the new labels, cleaned, and confirms', async () => {
    const fetchMock = stubGateway();
    renderAt(`/apprentis/${APPRENTICE_ID}`);

    const technologies = await screen.findByRole('combobox', { name: 'Technologies' });
    addLabel(technologies, '  Docker ');
    addLabel(technologies, 'java');
    fireEvent.click(screen.getByRole('button', { name: 'Enregistrer' }));

    expect(await screen.findByText('Profil enregistré.')).toBeInTheDocument();
    const patch = fetchMock.mock.calls.find(([, init]) => init?.method === 'PATCH');
    expect(JSON.parse(String(patch?.[1]?.body))).toEqual({
      skills: ['Gestion de projet'],
      technologies: ['Java', 'React', 'Docker'],
    });
  });

  it('shows the reason the service gives for refusing the profile', async () => {
    stubGateway((url, init) =>
      init?.method === 'PATCH'
        ? Response.json({ detail: 'Un libellé est trop long.' }, { status: 400 })
        : defaultGateway(url, init),
    );
    renderAt(`/apprentis/${APPRENTICE_ID}`);

    addLabel(await screen.findByRole('combobox', { name: 'Compétences' }), 'Agilité');
    fireEvent.click(screen.getByRole('button', { name: 'Enregistrer' }));

    expect(await screen.findByText('Un libellé est trop long.')).toBeInTheDocument();
  });

  it('blocks saving a label longer than 100 characters', async () => {
    stubGateway();
    renderAt(`/apprentis/${APPRENTICE_ID}`);

    addLabel(await screen.findByRole('combobox', { name: 'Compétences' }), 'x'.repeat(101));

    expect(screen.getByText(/dépasse 100 caractères/)).toBeInTheDocument();
    expect(screen.getByRole('button', { name: 'Enregistrer' })).toBeDisabled();
  });

  it('tells an apprentice they cannot open another apprentice’s profile', async () => {
    stubGateway(() => Response.json({ detail: 'Forbidden' }, { status: 403 }));
    renderAt('/apprentis/5a1e0000-0000-4000-8000-000000000002');

    expect(await screen.findByText('Vous n’avez pas accès à ce profil.')).toBeInTheDocument();
  });

  it('asks to contact HR when no apprentice file is linked to the account', async () => {
    stubGateway(() => Response.json({ detail: 'Not found' }, { status: 404 }));
    renderAt('/apprentis/moi');

    expect(
      await screen.findByText('Aucune fiche apprenti n’est rattachée à votre compte. Contactez le service RH.'),
    ).toBeInTheDocument();
  });

  it('keeps the placeholder for the school until story E01', async () => {
    const fetchMock = stubGateway();
    renderAt(`/apprentis/${APPRENTICE_ID}`, ['SCHOOL']);

    expect(screen.getByRole('heading', { name: 'Fiche apprenti' })).toBeInTheDocument();
    await waitFor(() => expect(fetchMock).not.toHaveBeenCalled());
  });
});
