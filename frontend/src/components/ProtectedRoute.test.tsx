import { fireEvent, render, screen } from '@testing-library/react';
import { describe, expect, it, vi } from 'vitest';
import { AuthContext, type AuthState } from '../services/auth/AuthContext';
import type { Role } from '../types/role';
import { ProtectedRoute } from './ProtectedRoute';

function authState(overrides: Partial<AuthState>): AuthState {
  return {
    isInitialized: true,
    error: null,
    isAuthenticated: true,
    roles: [],
    userId: undefined,
    userName: undefined,
    login: vi.fn(async () => undefined),
    logout: vi.fn(async () => undefined),
    getAccessToken: vi.fn(async () => 'token'),
    handleUnauthorized: vi.fn(),
    ...overrides,
  };
}

function renderRoute(auth: AuthState, allowedRoles?: readonly Role[]) {
  return render(
    <AuthContext.Provider value={auth}>
      <ProtectedRoute allowedRoles={allowedRoles}>
        <p>Protected page</p>
      </ProtectedRoute>
    </AuthContext.Provider>,
  );
}

describe('ProtectedRoute', () => {
  it('waits while the session is being checked, without redirecting', () => {
    const auth = authState({ isInitialized: false, isAuthenticated: false });

    renderRoute(auth, ['HR']);

    expect(screen.getByLabelText('Connexion en cours')).toBeInTheDocument();
    expect(auth.login).not.toHaveBeenCalled();
  });

  it('sends an anonymous user to the Keycloak login page', () => {
    const auth = authState({ isAuthenticated: false });

    renderRoute(auth, ['HR']);

    expect(auth.login).toHaveBeenCalledTimes(1);
    expect(screen.queryByText('Protected page')).not.toBeInTheDocument();
  });

  it('explains that authentication is unavailable instead of redirecting to an error page', () => {
    const auth = authState({ error: 'unavailable', isAuthenticated: false });

    renderRoute(auth, ['HR']);

    expect(screen.getByRole('alert')).toHaveTextContent('Service d’authentification indisponible');
    expect(auth.login).not.toHaveBeenCalled();
  });

  it('stops redirecting when the platform keeps rejecting the session', () => {
    const auth = authState({ error: 'session-rejected', isAuthenticated: true, roles: ['HR'] });

    renderRoute(auth, ['HR']);

    expect(screen.getByRole('alert')).toHaveTextContent('La plateforme refuse votre session');
    expect(screen.queryByText('Protected page')).not.toBeInTheDocument();
    expect(auth.login).not.toHaveBeenCalled();
  });

  it('lets a user whose session is rejected log out', () => {
    const auth = authState({ error: 'session-rejected', isAuthenticated: true, roles: ['HR'] });

    renderRoute(auth, ['HR']);
    fireEvent.click(screen.getByRole('button', { name: 'Se déconnecter' }));

    expect(auth.logout).toHaveBeenCalledTimes(1);
  });

  it('offers no logout while Keycloak is unavailable', () => {
    renderRoute(authState({ error: 'unavailable', isAuthenticated: false }), ['HR']);

    expect(screen.queryByRole('button', { name: 'Se déconnecter' })).not.toBeInTheDocument();
  });

  it('shows the page to a user holding an allowed role', () => {
    renderRoute(authState({ roles: ['APPRENTICE'] }), ['APPRENTICE', 'MASTER']);

    expect(screen.getByText('Protected page')).toBeInTheDocument();
  });

  it('grants access when only one of several roles is allowed (union of rights)', () => {
    renderRoute(authState({ roles: ['SCHOOL', 'HR'] }), ['HR']);

    expect(screen.getByText('Protected page')).toBeInTheDocument();
  });

  it('denies access when no role is allowed, e.g. the school on project pages (R7)', () => {
    renderRoute(authState({ roles: ['SCHOOL'] }), ['APPRENTICE', 'HR', 'PROJECT_MANAGER']);

    expect(screen.getByRole('heading', { name: 'Accès refusé' })).toBeInTheDocument();
    expect(screen.queryByText('Protected page')).not.toBeInTheDocument();
  });

  it('opens a page without allowed roles to every authenticated user', () => {
    renderRoute(authState({ roles: [] }));

    expect(screen.getByText('Protected page')).toBeInTheDocument();
  });
});
