import { Alert, Button, CircularProgress, Stack, Typography } from '@mui/material';
import { useState } from 'react';
import { Link as RouterLink } from 'react-router';
import { usePortfolio } from '../../hooks/usePortfolio';
import { defaultPeriod } from '../dashboard/period';
import { HomeCard } from './HomeCard';

function plural(count: number, one: string, many: string): string {
  return `${count} ${count === 1 ? one : many}`;
}

/** U05 for HR and the management: overload and conflict alerts of the coming 90 days. */
export function PortfolioAlerts() {
  const [period] = useState(() => defaultPeriod());
  const portfolio = usePortfolio(period);
  let content;
  if (portfolio.isPending) {
    content = <CircularProgress size={24} aria-label="Chargement des alertes" />;
  } else if (portfolio.isError) {
    content = <Alert severity="error">Impossible de charger les alertes.</Alert>;
  } else {
    const { alerts, lateMilestones } = portfolio.data;
    const fullLoads = alerts.filter((alert) => alert.reason === 'FULL_LOAD').length;
    const conflicts = alerts.length - fullLoads;
    content = (
      <Stack spacing={1} sx={{ alignItems: 'flex-start' }}>
        {alerts.length === 0 && lateMilestones.length === 0 ? (
          <Typography color="text.secondary">Aucune alerte pour les 90 prochains jours.</Typography>
        ) : (
          <>
            <Typography>{plural(fullLoads, 'alerte de surcharge', 'alertes de surcharge')}</Typography>
            <Typography>{plural(conflicts, 'conflit de calendrier', 'conflits de calendrier')}</Typography>
            <Typography>{plural(lateMilestones.length, 'jalon en retard', 'jalons en retard')}</Typography>
          </>
        )}
        <Button component={RouterLink} to="/tableau-de-bord" size="small">
          Ouvrir le tableau de bord
        </Button>
      </Stack>
    );
  }
  return <HomeCard title="Alertes">{content}</HomeCard>;
}
