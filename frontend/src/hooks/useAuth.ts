import { useContext } from 'react';
import { AuthContext, type AuthState } from '../services/auth/AuthContext';

export function useAuth(): AuthState {
  const auth = useContext(AuthContext);
  if (!auth) {
    throw new Error('useAuth must be used inside <KeycloakProvider>');
  }
  return auth;
}
