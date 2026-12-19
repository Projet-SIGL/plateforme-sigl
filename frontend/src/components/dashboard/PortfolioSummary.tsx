import { Alert, Box, Link, List, ListItem, ListItemText, Paper, Stack, Typography } from '@mui/material';
import { useId, type ReactNode } from 'react';
import { Link as RouterLink } from 'react-router';
import { useEmployeeNames } from '../../hooks/useEmployeeNames';
import type { Portfolio, PortfolioAlert } from '../../types/dashboard';
import type { ProjectStatus } from '../../types/project';
import { formatLocalDate } from '../project/formatLocalDate';
import { apprenticeName } from './apprenticeName';

const STATUS_LABELS: Record<ProjectStatus, string> = {
  DRAFT: 'Brouillon',
  IN_PROGRESS: 'En cours',
  SUSPENDED: 'Suspendus',
  CLOSED: 'Clôturés',
  ARCHIVED: 'Archivés',
};

const STATUS_ORDER: ProjectStatus[] = ['IN_PROGRESS', 'DRAFT', 'SUSPENDED', 'CLOSED', 'ARCHIVED'];

function Section({ title, children }: { title: string; children: ReactNode }) {
  const headingId = useId();
  return (
    <Paper component="section" variant="outlined" sx={{ p: 3 }} aria-labelledby={headingId}>
      <Typography id={headingId} variant="h6" component="h2" gutterBottom>
        {title}
      </Typography>
      {children}
    </Paper>
  );
}

function alertText(alert: PortfolioAlert): string {
  if (alert.reason === 'FULL_LOAD') {
    return 'Charge de 100 % ou plus sur la période';
  }
  const where = alert.projectName ? ` (${alert.projectName})` : '';
  const when = alert.date ? ` le ${formatLocalDate(alert.date)}` : '';
  return `Jalon pendant l’école ou un examen${when}${where}`;
}

/** Story L04: projects per status, late milestones and alerts of the portfolio. */
export function PortfolioSummary({ portfolio }: { portfolio: Portfolio }) {
  const names = useEmployeeNames(portfolio.alerts.map((alert) => alert.apprenticeId));
  return (
    <Stack spacing={3}>
      <Section title="Projets par état">
        <Box
          component="dl"
          sx={{ display: 'grid', gridTemplateColumns: 'repeat(auto-fit, minmax(140px, 1fr))', gap: 2, m: 0 }}
        >
          {STATUS_ORDER.map((status) => (
            <Paper key={status} variant="outlined" sx={{ p: 2 }}>
              <Typography component="dt" variant="body2" color="text.secondary">
                {STATUS_LABELS[status]}
              </Typography>
              <Typography component="dd" variant="h4" sx={{ m: 0 }}>
                {portfolio.projectsByStatus[status] ?? 0}
              </Typography>
            </Paper>
          ))}
        </Box>
      </Section>

      <Section title="Jalons en retard">
        {portfolio.lateMilestones.length === 0 ? (
          <Typography color="text.secondary">Aucun jalon en retard.</Typography>
        ) : (
          <List disablePadding aria-label="Jalons en retard">
            {portfolio.lateMilestones.map((milestone) => (
              <ListItem key={milestone.milestoneId} disableGutters>
                <ListItemText
                  primary={milestone.label}
                  secondary={
                    <>
                      <Link component={RouterLink} to={`/projets/${milestone.projectId}`}>
                        {milestone.projectName}
                      </Link>
                      {` · prévu le ${formatLocalDate(milestone.dueDate)}`}
                    </>
                  }
                />
              </ListItem>
            ))}
          </List>
        )}
      </Section>

      <Section
        title={`Alertes du ${formatLocalDate(portfolio.alertsFrom)} au ${formatLocalDate(portfolio.alertsTo)}`}
      >
        {portfolio.alerts.length === 0 ? (
          <Typography color="text.secondary">Aucune alerte sur la période.</Typography>
        ) : (
          <Stack spacing={1} role="list" aria-label="Alertes">
            {portfolio.alerts.map((alert, index) => (
              <Alert
                key={`${alert.apprenticeId}-${alert.reason}-${alert.projectId ?? ''}-${alert.date ?? ''}-${index}`}
                severity={alert.reason === 'FULL_LOAD' ? 'warning' : 'error'}
                role="listitem"
              >
                <strong>{apprenticeName(names, alert.apprenticeId)}</strong> : {alertText(alert)}
              </Alert>
            ))}
          </Stack>
        )}
      </Section>
    </Stack>
  );
}
