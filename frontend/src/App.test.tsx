import { render, screen } from '@testing-library/react';
import { ThemeProvider } from '@mui/material';
import { MemoryRouter } from 'react-router';
import { describe, expect, it } from 'vitest';
import { App } from './App';
import { AuthContext, type AuthState } from './services/auth/AuthContext';
import { theme } from './theme/theme';
import type { Role } from './types/role';

function authAs(roles: Role[]): AuthState {
  return {
    isInitialized: true,
    error: null,
    isAuthenticated: true,
    roles,
    userName: 'Demo user',
    login: async () => undefined,
    logout: async () => undefined,
    getAccessToken: async () => 'token-1',
    handleUnauthorized: () => undefined,
  };
}

function renderAt(path: string, roles: Role[] = []) {
  return render(
    <ThemeProvider theme={theme}>
      <AuthContext.Provider value={authAs(roles)}>
        <MemoryRouter initialEntries={[path]}>
          <App />
        </MemoryRouter>
      </AuthContext.Provider>
    </ThemeProvider>,
  );
}

describe('App', () => {
  it('renders the platform title inside the SIGL theme', () => {
    renderAt('/');

    expect(screen.getByRole('heading', { level: 1, name: 'Plateforme SIGL' })).toBeInTheDocument();
  });

  it('keeps « Mon emploi du temps » for apprentices', () => {
    renderAt('/emploi-du-temps', ['COLLABORATOR']);

    expect(screen.getByRole('heading', { level: 1, name: 'Accès refusé' })).toBeInTheDocument();
  });
});
