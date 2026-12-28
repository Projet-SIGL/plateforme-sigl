import { useQuery } from '@tanstack/react-query';
import { render, screen, waitFor } from '@testing-library/react';
import { afterEach, describe, expect, it } from 'vitest';
import { AppProviders } from './AppProviders';
import { ApiError } from './services/api/apiClient';
import { createFakeKeycloak } from './test/fakeKeycloak';

function FailingPage() {
  const { isError } = useQuery({
    queryKey: ['projects'],
    queryFn: async () => {
      throw new ApiError(401, 'unauthorized');
    },
  });
  return <p>{isError ? 'failed' : 'loading'}</p>;
}

afterEach(() => {
  window.sessionStorage.clear();
});

describe('AppProviders', () => {
  it('sends a 401 from the gateway to the Keycloak login, through the loop guard', async () => {
    const { fake, client } = createFakeKeycloak({ authenticated: true, roles: ['HR'] });

    render(
      <AppProviders keycloak={client}>
        <FailingPage />
      </AppProviders>,
    );

    expect(await screen.findByText('failed')).toBeInTheDocument();
    await waitFor(() => expect(fake.login).toHaveBeenCalledTimes(1));
    expect(window.sessionStorage.getItem('sigl.auth.forcedLoginAt')).not.toBeNull();
  });
});
