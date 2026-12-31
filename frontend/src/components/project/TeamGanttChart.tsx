import { Alert, Box, CircularProgress, Paper, Stack, Tooltip, Typography } from '@mui/material';
import { useId, type ReactNode } from 'react';
import { useEmployeeNames } from '../../hooks/useEmployeeNames';
import { useTeamGantt } from '../../hooks/useTeamGantt';
import { ApiError } from '../../services/api/apiClient';
import type { GanttBar, GanttRow, Overload } from '../../types/gantt';
import { formatEmployeeName } from './formatEmployeeName';
import { formatLocalDate } from './formatLocalDate';
import { barPosition } from './ganttScale';

const STATUS_LABELS: Record<GanttBar['status'], string> = {
  PROPOSED: 'proposée',
  VALIDATED: 'validée',
  REJECTED: 'refusée',
  ENDED: 'terminée',
};

function period(start: string, end: string): string {
  return `du ${formatLocalDate(start)} au ${formatLocalDate(end)}`;
}

function barLabel(bar: GanttBar): string {
  return `${bar.role}, ${bar.assignmentRate} %, ${STATUS_LABELS[bar.status]}, ${period(bar.startDate, bar.endDate)}`;
}

function overloadLabel(overload: Overload): string {
  return `Surcharge à ${overload.totalRate} % ${period(overload.start, overload.end)}`;
}

function Row({ row, name, from, to }: { row: GanttRow; name: string; from: string; to: string }) {
  return (
    <Box
      role="listitem"
      aria-label={name}
      sx={{ display: 'grid', gridTemplateColumns: 'minmax(110px, 200px) 1fr', gap: 2, alignItems: 'center' }}
    >
      <Typography variant="body2" noWrap>
        {name}
      </Typography>
      <Box sx={{ position: 'relative', height: 32, bgcolor: 'action.hover', borderRadius: 1 }}>
        {row.overloads.map((overload) => {
          const { left, width } = barPosition(overload.start, overload.end, from, to);
          return (
            <Tooltip key={overload.start} title={overloadLabel(overload)}>
              <Box
                role="img"
                aria-label={overloadLabel(overload)}
                sx={{
                  position: 'absolute',
                  top: 0,
                  bottom: 0,
                  left: `${left}%`,
                  width: `${width}%`,
                  bgcolor: 'error.light',
                  opacity: 0.35,
                }}
              />
            </Tooltip>
          );
        })}
        {row.assignments.map((bar) => {
          const { left, width } = barPosition(bar.startDate, bar.endDate, from, to);
          return (
            <Tooltip key={bar.assignmentId} title={barLabel(bar)}>
              <Box
                role="img"
                aria-label={barLabel(bar)}
                sx={{
                  position: 'absolute',
                  top: 6,
                  bottom: 6,
                  left: `${left}%`,
                  width: `${width}%`,
                  minWidth: 4,
                  borderRadius: 1,
                  bgcolor: bar.status === 'VALIDATED' ? 'primary.main' : 'primary.light',
                  border: bar.status === 'PROPOSED' ? '1px dashed' : 'none',
                  borderColor: 'primary.dark',
                  color: 'primary.contrastText',
                  fontSize: 12,
                  lineHeight: '20px',
                  px: 0.5,
                  overflow: 'hidden',
                  whiteSpace: 'nowrap',
                }}
              >
                {bar.assignmentRate} %
              </Box>
            </Tooltip>
          );
        })}
      </Box>
    </Box>
  );
}

/**
 * Story C15: one line per team member and assigned apprentice, one bar per assignment on this
 * project, and the periods where their assignments on all projects exceed 100 % in red.
 * Renders nothing for a user who is not the manager of this project (403).
 */
export function TeamGanttChart({ projectId }: { projectId: string }) {
  const headingId = useId();
  const gantt = useTeamGantt(projectId);
  const names = useEmployeeNames(gantt.data?.members.map((member) => member.userId) ?? []);

  if (gantt.isError && gantt.error instanceof ApiError && gantt.error.status === 403) {
    return null;
  }
  return (
    <Paper component="section" variant="outlined" sx={{ p: 3 }} aria-labelledby={headingId}>
      <Typography id={headingId} variant="h6" component="h2" gutterBottom>
        Charge de l’équipe
      </Typography>
      <GanttContent gantt={gantt} names={names} />
    </Paper>
  );
}

function GanttContent({
  gantt,
  names,
}: {
  gantt: ReturnType<typeof useTeamGantt>;
  names: ReturnType<typeof useEmployeeNames>;
}): ReactNode {
  if (gantt.isPending) {
    return <CircularProgress size={24} aria-label="Chargement de la charge de l’équipe" />;
  }
  if (gantt.isError) {
    return <Alert severity="error">Impossible de charger la charge de l’équipe. Réessayez dans quelques instants.</Alert>;
  }
  const { from, to, members } = gantt.data;
  if (members.length === 0) {
    return <Typography color="text.secondary">Aucun membre ni apprenti affecté pour le moment.</Typography>;
  }
  const overloaded = members.filter((member) => member.overloads.length > 0).length;
  return (
    <Stack spacing={2}>
      <Typography variant="body2" color="text.secondary">
        Du {formatLocalDate(from)} au {formatLocalDate(to)}. Les zones rouges signalent un total de plus de 100 % sur
        l’ensemble des projets.
      </Typography>
      {overloaded > 0 && (
        <Alert severity="warning">
          {overloaded === 1 ? '1 membre est en surcharge' : `${overloaded} membres sont en surcharge`} sur la période.
        </Alert>
      )}
      <Stack spacing={1} role="list" aria-label="Charge de l’équipe">
        {members.map((row) => {
          const found = names.data?.find((name) => name.userId === row.userId);
          return (
            <Row key={row.userId} row={row} name={found ? formatEmployeeName(found) : 'Membre'} from={from} to={to} />
          );
        })}
      </Stack>
    </Stack>
  );
}
