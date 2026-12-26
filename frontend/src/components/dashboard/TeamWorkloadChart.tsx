import { Alert, Box, Chip, CircularProgress, LinearProgress, Link, Paper, Stack, Typography } from '@mui/material';
import { useId, type ReactNode } from 'react';
import { Link as RouterLink } from 'react-router';
import { useEmployeeNames } from '../../hooks/useEmployeeNames';
import { useWorkload } from '../../hooks/useWorkload';
import type { Period, PersonLoad } from '../../types/dashboard';
import { apprenticeName } from './apprenticeName';

function LoadBar({ name, load }: { name: string; load: PersonLoad }) {
  const labelId = useId();
  return (
    <Box role="listitem" sx={{ display: 'grid', gridTemplateColumns: 'minmax(120px, 220px) 1fr 56px', gap: 2, alignItems: 'center' }}>
      <Typography id={labelId} variant="body2" noWrap>
        {name}
      </Typography>
      <LinearProgress
        variant="determinate"
        // The bar stops at 100 %; the figure and the colour tell an overload.
        value={Math.min(load.totalRate, 100)}
        color={load.overloaded ? 'error' : load.totalRate >= 100 ? 'warning' : 'primary'}
        aria-labelledby={labelId}
        aria-valuetext={`${load.totalRate} %`}
        sx={{ height: 10, borderRadius: 5 }}
      />
      <Typography variant="body2" sx={{ textAlign: 'right', fontWeight: load.overloaded ? 700 : 400 }}>
        {load.totalRate} %
      </Typography>
    </Box>
  );
}

function Group({ title, children }: { title: ReactNode; children: ReactNode }) {
  return (
    <Stack spacing={1}>
      <Typography variant="subtitle2" component="h3">
        {title}
      </Typography>
      <Stack spacing={1} role="list">
        {children}
      </Stack>
    </Stack>
  );
}

/** Story L05: total rate of each apprentice and of each team member over the period. */
export function TeamWorkloadChart({ period }: { period: Period }) {
  const headingId = useId();
  const workload = useWorkload(period);
  const ids = workload.data
    ? [...workload.data.apprentices.map((a) => a.userId), ...workload.data.teams.flatMap((t) => t.members.map((m) => m.userId))]
    : [];
  const names = useEmployeeNames(ids);

  let content: ReactNode;
  if (workload.isPending) {
    content = <CircularProgress size={24} aria-label="Chargement de la charge" />;
  } else if (workload.isError) {
    content = <Alert severity="error">Impossible de charger la charge. Réessayez dans quelques instants.</Alert>;
  } else {
    const { apprentices, teams } = workload.data;
    const overloaded = apprentices.filter((a) => a.overloaded).length;
    content = (
      <Stack spacing={3}>
        {overloaded > 0 && (
          <Alert severity="error">
            {overloaded === 1 ? '1 apprenti dépasse' : `${overloaded} apprentis dépassent`} 100 % sur la période.
          </Alert>
        )}
        <Group title="Apprentis">
          {apprentices.length === 0 ? (
            <Typography color="text.secondary">Aucune affectation sur la période.</Typography>
          ) : (
            apprentices.map((load) => (
              <LoadBar key={load.userId} name={apprenticeName(names, load.userId)} load={load} />
            ))
          )}
        </Group>
        {teams.map((team) => (
          <Group
            key={team.teamId}
            title={
              <>
                {team.teamName} ·{' '}
                <Link component={RouterLink} to={`/projets/${team.projectId}`}>
                  {team.projectName}
                </Link>
                {team.overloaded && <Chip label="Surcharge" color="error" size="small" sx={{ ml: 1 }} />}
              </>
            }
          >
            {team.members.map((load) => (
              <LoadBar key={load.userId} name={apprenticeName(names, load.userId, 'Membre')} load={load} />
            ))}
          </Group>
        ))}
      </Stack>
    );
  }

  return (
    <Paper component="section" variant="outlined" sx={{ p: 3 }} aria-labelledby={headingId}>
      <Typography id={headingId} variant="h6" component="h2" gutterBottom>
        Charge des apprentis et des équipes
      </Typography>
      {content}
    </Paper>
  );
}
