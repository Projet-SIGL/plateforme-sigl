import { ThemeProvider } from '@mui/material';
import { QueryClient, QueryClientProvider } from '@tanstack/react-query';
import { fireEvent, render, screen, waitFor, within } from '@testing-library/react';
import { useState } from 'react';
import { afterEach, beforeEach, describe, expect, it, vi } from 'vitest';
import { AuthContext, type AuthState } from '../../services/auth/AuthContext';
import { theme } from '../../theme/theme';
import type { School } from '../../types/school';
import { SchoolPicker } from './SchoolPicker';

const auth: AuthState = {
  isInitialized: true,
  error: null,
  isAuthenticated: true,
  roles: ['HR'],
  userName: 'Sophie Laurent',
  login: async () => undefined,
  logout: async () => undefined,
  getAccessToken: async () => 'token-1',
  handleUnauthorized: () => undefined,
};

const ESEO: School = { id: 'school-1', name: 'ESEO', address: '10 bd Jean Jeanneteau, Angers' };
const ENSIM: School = { id: 'school-2', name: 'ENSIM', address: 'Rue Aristote, Le Mans' };

type Handler = (url: string, init: RequestInit) => Response | Promise<Response>;

function stubGateway(handler: Handler) {
  const fetchMock = vi.fn(async (input: RequestInfo | URL, init: RequestInit = {}) => handler(String(input), init));
  vi.stubGlobal('fetch', fetchMock);
  return fetchMock;
}

/** Lists the schools whose name contains `recherche`, like the Apprentis service. */
function listSchools(url: string, schools: School[]) {
  const search = new URL(url).searchParams.get('recherche')?.toLowerCase() ?? '';
  return Response.json(schools.filter((school) => school.name.toLowerCase().includes(search)));
}

let selected: School | null = null;

function Harness() {
  const [value, setValue] = useState<School | null>(null);
  return (
    <SchoolPicker
      value={value}
      onChange={(school) => {
        selected = school;
        setValue(school);
      }}
    />
  );
}

function renderPicker() {
  const queryClient = new QueryClient({ defaultOptions: { queries: { retry: false }, mutations: { retry: false } } });
  return render(
    <ThemeProvider theme={theme}>
      <AuthContext.Provider value={auth}>
        <QueryClientProvider client={queryClient}>
          <Harness />
        </QueryClientProvider>
      </AuthContext.Provider>
    </ThemeProvider>,
  );
}

function typeInPicker(text: string) {
  const input = screen.getByRole('combobox', { name: 'École' });
  // Like a user: the field has the focus while they type, otherwise MUI resets the text.
  input.focus();
  fireEvent.change(input, { target: { value: text } });
  return input;
}

beforeEach(() => {
  selected = null;
  vi.stubEnv('VITE_API_BASE_URL', 'http://gateway.test/api');
});

afterEach(() => {
  vi.unstubAllEnvs();
  vi.unstubAllGlobals();
});

describe('SchoolPicker', () => {
  it('selects an existing school without recreating it', async () => {
    const fetchMock = stubGateway((url) => listSchools(url, [ESEO, ENSIM]));
    renderPicker();

    typeInPicker('ese');
    // The search is sent once typing pauses (SEARCH_DELAY_MS).
    await waitFor(() =>
      expect(fetchMock.mock.calls.map(([url]) => String(url))).toContain('http://gateway.test/api/ecoles?recherche=ese'),
    );
    fireEvent.click(await screen.findByRole('option', { name: 'ESEO' }));

    expect(selected).toEqual(ESEO);
    expect(fetchMock.mock.calls.every(([, init]) => (init?.method ?? 'GET') === 'GET')).toBe(true);
  });

  it('offers no new school when the typed name already exists', async () => {
    stubGateway((url) => listSchools(url, [ESEO]));
    renderPicker();

    typeInPicker('eseo');

    await screen.findByRole('option', { name: 'ESEO' });
    expect(screen.queryByRole('option', { name: /Ajouter l’école/ })).not.toBeInTheDocument();
  });

  it('registers a new school with its address and selects it', async () => {
    const created: School = { id: 'school-3', name: 'IUT de Laval', address: '52 rue des Docteurs Calmette, Laval' };
    const fetchMock = stubGateway((url, init) =>
      init.method === 'POST' ? Response.json(created, { status: 201 }) : listSchools(url, [ESEO]),
    );
    renderPicker();

    typeInPicker('IUT de Laval');
    fireEvent.click(await screen.findByRole('option', { name: 'Ajouter l’école « IUT de Laval »' }));
    const dialog = screen.getByRole('dialog', { name: 'Nouvelle école' });
    expect(within(dialog).getByRole('textbox', { name: 'Nom de l’école' })).toHaveValue('IUT de Laval');
    const save = within(dialog).getByRole('button', { name: 'Enregistrer l’école' });
    expect(save).toBeDisabled();

    fireEvent.change(within(dialog).getByRole('textbox', { name: 'Adresse' }), {
      target: { value: ' 52 rue des Docteurs Calmette, Laval ' },
    });
    fireEvent.click(save);

    await waitFor(() => expect(selected).toEqual(created));
    expect(screen.queryByRole('dialog')).not.toBeInTheDocument();
    const post = fetchMock.mock.calls.find(([, init]) => init?.method === 'POST');
    expect(String(post?.[0])).toBe('http://gateway.test/api/ecoles');
    expect(JSON.parse(String(post?.[1]?.body))).toEqual({
      name: 'IUT de Laval',
      address: '52 rue des Docteurs Calmette, Laval',
    });
  });

  it('lets the user pick the existing school when the name is taken (409)', async () => {
    stubGateway((url, init) =>
      init.method === 'POST'
        ? Response.json({ status: 409, detail: 'exists', existingSchool: ESEO }, { status: 409 })
        : listSchools(url, []),
    );
    renderPicker();

    typeInPicker('E.S.E.O');
    fireEvent.click(await screen.findByRole('option', { name: 'Ajouter l’école « E.S.E.O »' }));
    const dialog = screen.getByRole('dialog', { name: 'Nouvelle école' });
    fireEvent.change(within(dialog).getByRole('textbox', { name: 'Adresse' }), { target: { value: 'Angers' } });
    fireEvent.click(within(dialog).getByRole('button', { name: 'Enregistrer l’école' }));

    expect(await within(dialog).findByText('Une école porte déjà ce nom.')).toBeInTheDocument();
    fireEvent.click(within(dialog).getByRole('button', { name: 'Choisir ESEO' }));

    expect(selected).toEqual(ESEO);
  });

  it('explains a failed registration without closing the form', async () => {
    stubGateway((url, init) =>
      init.method === 'POST' ? new Response(null, { status: 503 }) : listSchools(url, []),
    );
    renderPicker();

    typeInPicker('ENSIM');
    fireEvent.click(await screen.findByRole('option', { name: 'Ajouter l’école « ENSIM »' }));
    const dialog = screen.getByRole('dialog', { name: 'Nouvelle école' });
    fireEvent.change(within(dialog).getByRole('textbox', { name: 'Adresse' }), { target: { value: 'Le Mans' } });
    fireEvent.click(within(dialog).getByRole('button', { name: 'Enregistrer l’école' }));

    expect(
      await within(dialog).findByText('Impossible d’enregistrer l’école. Réessayez dans quelques instants.'),
    ).toBeInTheDocument();
    expect(selected).toBeNull();
  });
});
