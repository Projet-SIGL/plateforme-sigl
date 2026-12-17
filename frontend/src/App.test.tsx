import { ThemeProvider } from '@mui/material';
import { fireEvent, render, screen, within } from '@testing-library/react';
import { MemoryRouter } from 'react-router';
import { afterEach, describe, expect, it, vi } from 'vitest';
import { App } from './App';
import { AuthContext, type AuthState } from './services/auth/AuthContext';
import { theme } from './theme/theme';
import type { Role } from './types/role';

vi.mock('./pages/SchedulePage', () => ({
  SchedulePage: () => <h1>Calendar of the apprentice</h1>,
}));

vi.mock('./pages/ProjectPage', () => ({
  ProjectPage: ({ projectId }: { projectId: string }) => <h1>Project {projectId}</h1>,
}));

function authState(roles: Role[], overrides: Partial<AuthState> = {}): AuthState {
  return {
    isInitialized: true,
    isAuthenticated: true,
    error: null,
    roles,
    userName: 'Sophie Laurent',
    login: vi.fn(async () => undefined),
    logout: vi.fn(async () => undefined),
    getAccessToken: vi.fn(async () => 'token'),
    handleUnauthorized: vi.fn(),
    ...overrides,
  };
}

function renderApp(path: string, auth: AuthState) {
  return render(
    <AuthContext.Provider value={auth}>
      <ThemeProvider theme={theme}>
        <MemoryRouter initialEntries={[path]}>
          <App />
        </MemoryRouter>
      </ThemeProvider>
    </AuthContext.Provider>,
  );
}

function mainNavigation() {
  return screen.getByRole('navigation', { name: 'Navigation principale' });
}

function navigationLabels() {
  return within(mainNavigation())
    .getAllByRole('link')
    .map((link) => link.textContent);
}

describe('App', () => {
  afterEach(() => {
    vi.unstubAllGlobals();
    localStorage.clear();
  });

  it('shows every section of the navigation tree to HR', () => {
    renderApp('/', authState(['HR']));

    expect(screen.getByRole('heading', { level: 1, name: 'Bonjour Sophie Laurent' })).toBeInTheDocument();
    expect(navigationLabels()).toEqual(['Accueil', 'Emploi du temps', 'Projets', 'Apprentis', 'Tableau de bord']);
  });

  it('hides the projects from a school and refuses their pages (R7)', () => {
    renderApp('/projets/42', authState(['SCHOOL']));

    expect(navigationLabels()).toEqual(['Accueil', 'Emploi du temps', 'Apprentis']);
    expect(screen.getByRole('heading', { name: 'Accès refusé' })).toBeInTheDocument();
  });

  it('refuses the dashboard to an apprentice', () => {
    renderApp('/tableau-de-bord', authState(['APPRENTICE']));

    expect(navigationLabels()).toEqual(['Accueil', 'Emploi du temps', 'Projets']);
    expect(screen.getByRole('heading', { name: 'Accès refusé' })).toBeInTheDocument();
  });

  it('gives a user holding several roles the union of their links', () => {
    renderApp('/', authState(['APPRENTICE', 'MANAGEMENT']));

    expect(navigationLabels()).toEqual(['Accueil', 'Emploi du temps', 'Projets', 'Apprentis', 'Tableau de bord']);
  });

  it('mounts the project page with the id of the route', async () => {
    renderApp('/projets/42', authState(['PROJECT_MANAGER']));

    expect(await screen.findByRole('heading', { name: 'Project 42' })).toBeInTheDocument();
  });

  it('marks the section of a nested page as the current one', () => {
    renderApp('/projets/42/affecter', authState(['PROJECT_MANAGER']));

    expect(within(mainNavigation()).getByRole('link', { name: 'Projets' })).toHaveAttribute('aria-current', 'page');
    expect(within(mainNavigation()).getByRole('link', { name: 'Accueil' })).not.toHaveAttribute('aria-current');
    expect(screen.getByRole('heading', { name: 'Positionner un apprenti' })).toBeInTheDocument();
  });

  it('keeps the assignment form for project managers', () => {
    renderApp('/projets/42/affecter', authState(['COLLABORATOR']));

    expect(screen.getByRole('heading', { name: 'Accès refusé' })).toBeInTheDocument();
  });

  it('answers an unknown address with a not found page', () => {
    renderApp('/nimporte-quoi', authState(['HR']));

    expect(screen.getByRole('heading', { name: 'Page introuvable' })).toBeInTheDocument();
  });

  it('sends /login back to the home page once signed in', () => {
    renderApp('/login', authState(['HR']));

    expect(screen.getByRole('heading', { name: 'Bonjour Sophie Laurent' })).toBeInTheDocument();
  });

  it('sends an anonymous user to the login page before showing the layout', () => {
    const auth = authState([], { isAuthenticated: false });

    renderApp('/projets', auth);

    expect(auth.login).toHaveBeenCalledTimes(1);
    expect(screen.queryByRole('navigation')).not.toBeInTheDocument();
  });

  it('logs the user out from the account menu', () => {
    const auth = authState(['HR']);
    renderApp('/', auth);

    fireEvent.click(screen.getByRole('button', { name: 'Compte de Sophie Laurent' }));
    fireEvent.click(screen.getByRole('menuitem', { name: 'Se déconnecter' }));

    expect(auth.logout).toHaveBeenCalledTimes(1);
  });

  it('switches between the light and dark schemes', () => {
    renderApp('/', authState(['HR']));

    fireEvent.click(screen.getByRole('button', { name: 'Passer en mode sombre' }));
    fireEvent.click(screen.getByRole('button', { name: 'Passer en mode clair' }));

    expect(screen.getByRole('button', { name: 'Passer en mode sombre' })).toBeInTheDocument();
  });

  it('moves the links to a bottom navigation bar on a phone', () => {
    vi.stubGlobal(
      'matchMedia',
      vi.fn((query: string) => ({
        matches: query.includes('max-width'),
        media: query,
        addEventListener: vi.fn(),
        removeEventListener: vi.fn(),
        addListener: vi.fn(),
        removeListener: vi.fn(),
        onchange: null,
        dispatchEvent: vi.fn(),
      })),
    );

    renderApp('/apprentis/7', authState(['HR']));

    const navigation = mainNavigation();
    expect(screen.getAllByRole('navigation')).toHaveLength(1);
    expect(screen.getByRole('banner')).not.toContainElement(navigation);
    expect(within(navigation).getByRole('link', { name: 'Apprentis' })).toHaveAttribute('aria-current', 'page');
  });

  it('shows the calendar of an apprentice on « Mon emploi du temps » (P01)', async () => {
    renderApp('/emploi-du-temps', authState(['APPRENTICE']));

    expect(await screen.findByRole('heading', { name: 'Calendar of the apprentice' })).toBeInTheDocument();
  });

  it('keeps the upcoming page for the other roles of the schedule', () => {
    renderApp('/emploi-du-temps', authState(['MASTER']));

    expect(screen.getByRole('heading', { level: 1, name: 'Mon emploi du temps' })).toBeInTheDocument();
    expect(screen.queryByRole('heading', { name: 'Calendar of the apprentice' })).not.toBeInTheDocument();
  });
});
