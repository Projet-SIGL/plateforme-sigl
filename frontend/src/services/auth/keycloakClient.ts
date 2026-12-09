import Keycloak from 'keycloak-js';
import { requireEnv } from '../env';

export function createKeycloakClient(): Keycloak {
  return new Keycloak({
    url: requireEnv('VITE_KEYCLOAK_URL'),
    realm: requireEnv('VITE_KEYCLOAK_REALM'),
    clientId: requireEnv('VITE_KEYCLOAK_CLIENT_ID'),
  });
}
