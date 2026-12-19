import { Alert, CircularProgress, Container, Stack, Typography } from '@mui/material';
import { useState, type ReactNode } from 'react';
import { ExportIndicatorsButton } from '../components/dashboard/ExportIndicatorsButton';
import { PeriodPicker } from '../components/dashboard/PeriodPicker';
import { PortfolioSummary } from '../components/dashboard/PortfolioSummary';
import { TeamWorkloadChart } from '../components/dashboard/TeamWorkloadChart';
import { defaultPeriod, isValidPeriod } from '../components/dashboard/period';
import { usePortfolio } from '../hooks/usePortfolio';
import type { Period } from '../types/dashboard';

/**
 * HR and management dashboard (`/tableau-de-bord`): the portfolio (story L04) and the workload
 * (story L05), with their export (story L06). The last valid period stays on screen while the user edits the dates.
 */
export function DashboardPage() {
  const [period, setPeriod] = useState<Period>(() => defaultPeriod());
  const [appliedPeriod, setAppliedPeriod] = useState<Period>(period);
  const portfolio = usePortfolio(appliedPeriod);

  function changePeriod(next: Period) {
    setPeriod(next);
    if (isValidPeriod(next)) {
      setAppliedPeriod(next);
    }
  }

  let content: ReactNode;
  if (portfolio.isPending) {
    content = (
      <Stack sx={{ alignItems: 'center', py: 6 }}>
        <CircularProgress aria-label="Chargement du tableau de bord" />
      </Stack>
    );
  } else if (portfolio.isError) {
    content = <Alert severity="error">Impossible de charger le tableau de bord. Réessayez dans quelques instants.</Alert>;
  } else {
    content = <PortfolioSummary portfolio={portfolio.data} />;
  }

  return (
    <Container component="main" maxWidth="lg" sx={{ py: 4 }}>
      <Stack spacing={3}>
        <Stack
          direction={{ xs: 'column', md: 'row' }}
          spacing={2}
          sx={{ justifyContent: 'space-between', alignItems: { md: 'center' } }}
        >
          <Typography variant="h4" component="h1">
            Tableau de bord
          </Typography>
          <Stack direction={{ xs: 'column', sm: 'row' }} spacing={2} sx={{ alignItems: { sm: 'flex-start' } }}>
            <PeriodPicker period={period} onChange={changePeriod} />
            <ExportIndicatorsButton period={appliedPeriod} />
          </Stack>
        </Stack>
        {content}
        <TeamWorkloadChart period={appliedPeriod} />
      </Stack>
    </Container>
  );
}
