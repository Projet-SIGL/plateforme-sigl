import { QueryClientProvider } from '@tanstack/react-query';
import type Keycloak from 'keycloak-js';
import { useState, type ReactNode } from 'react';
import { useAuth } from './hooks/useAuth';
import { createQueryClient } from './services/api/queryClient';
import { KeycloakProvider } from './services/auth/KeycloakProvider';

interface AppProvidersProps {
  keycloak: Keycloak;
  children: ReactNode;
}

export function AppProviders({ keycloak, children }: AppProvidersProps) {
  return (
    <KeycloakProvider client={keycloak}>
      <AuthenticatedQueryClientProvider>{children}</AuthenticatedQueryClientProvider>
    </KeycloakProvider>
  );
}

/** Created inside the auth context so that a 401 goes through `handleUnauthorized` (loop guard). */
function AuthenticatedQueryClientProvider({ children }: { children: ReactNode }) {
  const { handleUnauthorized } = useAuth();
  // Created once with the first callback: KeycloakProvider keeps `handleUnauthorized` stable,
  // and its tests check it (a ref here is rejected by the react-hooks/refs lint rule).
  const [queryClient] = useState(() => createQueryClient(handleUnauthorized));
  return <QueryClientProvider client={queryClient}>{children}</QueryClientProvider>;
}
