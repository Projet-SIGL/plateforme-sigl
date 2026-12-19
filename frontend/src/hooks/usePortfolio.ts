import { useQuery } from '@tanstack/react-query';
import type { Period, Portfolio } from '../types/dashboard';
import { useApiClient } from './useApiClient';

/** Relative to `VITE_API_BASE_URL`, which already ends with the gateway's `/api` prefix. */
export function portfolioPath({ from, to }: Period): string {
  return `/projets/portefeuille?debut=${encodeURIComponent(from)}&fin=${encodeURIComponent(to)}`;
}

/**
 * Portfolio of the projects the user may see (story L04). The Projets service applies rule R8:
 * a confidential project the user is not named on is neither counted nor listed.
 */
export function usePortfolio(period: Period) {
  const request = useApiClient();
  return useQuery({
    queryKey: ['projets', 'portefeuille', period.from, period.to],
    queryFn: () => request<Portfolio>(portfolioPath(period)),
  });
}
