import { ThemeProvider } from '@mui/material';
import { focusManager, QueryClient, QueryClientProvider } from '@tanstack/react-query';
import { act, fireEvent, render, screen, waitFor } from '@testing-library/react';
import { afterEach, beforeEach, describe, expect, it, vi } from 'vitest';
import { AuthContext, type AuthState } from '../services/auth/AuthContext';
import { theme } from '../theme/theme';
import type { NotificationPreferences } from '../types/notificationPreferences';
import { NotificationPreferencesPage } from './NotificationPreferencesPage';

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

const ALL_ON: NotificationPreferences = {
  preferences: (['ASSIGNMENT', 'MEETING', 'MILESTONE', 'DOCUMENT', 'APPRAISAL'] as const).map((category) => ({
    category,
    inPlatform: true,
    email: true,
  })),
};

const MEETING_EMAIL = 'Réunion : par courriel';

/** The save answers with the body it received, as the Notifications service does. */
function stubGateway(save: (body: string) => Response = (body) => new Response(body)) {
  const fetchMock = vi.fn(async (_url: RequestInfo | URL, init?: RequestInit) =>
    init?.method === 'PUT' ? save(String(init.body)) : Response.json(ALL_ON),
  );
  vi.stubGlobal('fetch', fetchMock);
  return fetchMock;
}

function renderPage() {
  const queryClient = new QueryClient({ defaultOptions: { queries: { retry: false } } });
  return render(
    <ThemeProvider theme={theme}>
      <AuthContext.Provider value={auth}>
        <QueryClientProvider client={queryClient}>
          <NotificationPreferencesPage />
        </QueryClientProvider>
      </AuthContext.Provider>
    </ThemeProvider>,
  );
}

beforeEach(() => {
  vi.stubEnv('VITE_API_BASE_URL', 'http://gateway.test/api');
});

afterEach(() => {
  focusManager.setFocused(undefined);
  vi.unstubAllEnvs();
  vi.unstubAllGlobals();
});

describe('NotificationPreferencesPage', () => {
  it('shows the saved channels of the five kinds of events', async () => {
    const fetchMock = stubGateway();

    renderPage();

    expect(await screen.findAllByRole('checkbox', { checked: true })).toHaveLength(10);
    expect(screen.getAllByRole('rowheader').map((cell) => cell.textContent)).toEqual([
      'Affectation',
      'Réunion',
      'Jalon',
      'Document déposé',
      'Appréciation à rédiger',
    ]);
    expect(fetchMock.mock.calls[0][0]).toBe('http://gateway.test/api/notifications/preferences');
    expect(screen.getByRole('button', { name: 'Enregistrer' })).toBeDisabled();
  });

  it('saves every category with the e-mail turned off for meetings', async () => {
    const fetchMock = stubGateway();
    renderPage();

    fireEvent.click(await screen.findByRole('checkbox', { name: MEETING_EMAIL }));
    fireEvent.click(screen.getByRole('button', { name: 'Enregistrer' }));

    expect(await screen.findByText('Vos préférences sont enregistrées.')).toBeInTheDocument();
    const [url, init] = fetchMock.mock.calls[1];
    expect(url).toBe('http://gateway.test/api/notifications/preferences');
    expect(init?.method).toBe('PUT');
    expect(JSON.parse(String(init?.body))).toEqual({
      preferences: ALL_ON.preferences.map((preference) =>
        preference.category === 'MEETING' ? { ...preference, email: false } : preference,
      ),
    });
    expect(screen.getByRole('checkbox', { name: MEETING_EMAIL })).not.toBeChecked();
    expect(screen.getByRole('button', { name: 'Enregistrer' })).toBeDisabled();
  });

  it('keeps the choices on screen when the save fails', async () => {
    stubGateway(() => new Response(null, { status: 503 }));
    renderPage();

    fireEvent.click(await screen.findByRole('checkbox', { name: MEETING_EMAIL }));
    fireEvent.click(screen.getByRole('button', { name: 'Enregistrer' }));

    expect(await screen.findByText(/n’ont pas pu être enregistrées/)).toBeInTheDocument();
    expect(screen.getByRole('checkbox', { name: MEETING_EMAIL })).not.toBeChecked();
    expect(screen.getByRole('button', { name: 'Enregistrer' })).toBeEnabled();
  });

  it('does not overwrite a change made in another tab', async () => {
    let stored = ALL_ON;
    const fetchMock = vi.fn(async (_url: RequestInfo | URL, init?: RequestInit) =>
      init?.method === 'PUT' ? new Response(String(init.body)) : Response.json(stored),
    );
    vi.stubGlobal('fetch', fetchMock);
    renderPage();
    fireEvent.click(await screen.findByRole('checkbox', { name: MEETING_EMAIL }));

    stored = {
      preferences: ALL_ON.preferences.map((preference) =>
        preference.category === 'MILESTONE' ? { ...preference, email: false } : preference,
      ),
    };
    act(() => {
      focusManager.setFocused(false);
      focusManager.setFocused(true);
    });
    await waitFor(() => expect(screen.getByRole('checkbox', { name: 'Jalon : par courriel' })).not.toBeChecked());
    expect(screen.getByRole('checkbox', { name: MEETING_EMAIL })).not.toBeChecked();
    fireEvent.click(screen.getByRole('button', { name: 'Enregistrer' }));

    expect(await screen.findByText('Vos préférences sont enregistrées.')).toBeInTheDocument();
    const body = JSON.parse(String(fetchMock.mock.lastCall?.[1]?.body)) as NotificationPreferences;
    expect(body.preferences.filter(({ email }) => !email).map(({ category }) => category)).toEqual([
      'MEETING',
      'MILESTONE',
    ]);
  });

  it('reports preferences that cannot be loaded', async () => {
    vi.stubGlobal('fetch', vi.fn(async () => new Response(null, { status: 503 })));

    renderPage();

    expect(await screen.findByText(/Impossible de charger vos préférences/)).toBeInTheDocument();
    expect(screen.queryByRole('checkbox')).not.toBeInTheDocument();
  });
});
