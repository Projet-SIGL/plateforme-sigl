import type { QueryClient } from '@tanstack/react-query';
import { QueryClientProvider } from '@tanstack/react-query';
import type Keycloak from 'keycloak-js';
import type { ReactNode } from 'react';
import { KeycloakProvider } from './services/auth/KeycloakProvider';

interface AppProvidersProps {
  keycloak: Keycloak;
  queryClient: QueryClient;
  children: ReactNode;
}

export function AppProviders({ keycloak, queryClient, children }: AppProvidersProps) {
  return (
    <KeycloakProvider client={keycloak}>
      <QueryClientProvider client={queryClient}>{children}</QueryClientProvider>
    </KeycloakProvider>
  );
}
