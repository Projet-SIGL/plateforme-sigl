import { Box, CircularProgress } from '@mui/material';
import { useEffect, type ReactNode } from 'react';
import { useAuth } from '../hooks/useAuth';
import type { Role } from '../types/role';
import { AccessDenied } from './AccessDenied';

interface ProtectedRouteProps {
  /**
   * Roles allowed by the navigation tree (Part 1 §6). The user needs at least one of them,
   * since a user holding several roles gets the union of their rights (Part 2 §6).
   * Omit it for a page open to every authenticated user.
   */
  allowedRoles?: readonly Role[];
  children: ReactNode;
}

/**
 * Sends anonymous users to the Keycloak login page and hides the page from users without an
 * allowed role. This only shapes the interface: the gateway and each service check rights again.
 */
export function ProtectedRoute({ allowedRoles, children }: ProtectedRouteProps) {
  const { isInitialized, isAuthenticated, roles, login } = useAuth();
  const mustLogIn = isInitialized && !isAuthenticated;

  useEffect(() => {
    if (mustLogIn) {
      void login();
    }
  }, [mustLogIn, login]);

  if (!isAuthenticated) {
    return (
      <Box sx={{ display: 'flex', justifyContent: 'center', py: 8 }}>
        <CircularProgress aria-label="Connexion en cours" />
      </Box>
    );
  }

  if (allowedRoles && !allowedRoles.some((role) => roles.includes(role))) {
    return <AccessDenied />;
  }

  return <>{children}</>;
}
