import { Chip, List, ListItem, ListItemText, Typography } from '@mui/material';
import type { CalendarPeriod, PeriodType } from '../../types/apprentice';
import { formatLocalDate } from '../project/formatLocalDate';

const PERIOD_LABELS: Record<PeriodType, string> = {
  CLASS: 'École',
  COMPANY: 'Entreprise',
  EXAM: 'Examen',
};

const PERIOD_COLORS = { CLASS: 'info', COMPANY: 'success', EXAM: 'warning' } as const;

/** ISO local date of today, in the user's time zone. */
function today(): string {
  const now = new Date();
  const pad = (value: number) => String(value).padStart(2, '0');
  return `${now.getFullYear()}-${pad(now.getMonth() + 1)}-${pad(now.getDate())}`;
}

interface WorkStudyCalendarProps {
  periods: readonly CalendarPeriod[];
}

/** Work-study calendar of an apprentice, in date order, with the current period marked. */
export function WorkStudyCalendar({ periods }: WorkStudyCalendarProps) {
  if (periods.length === 0) {
    return <Typography color="text.secondary">Aucune période n’est encore saisie.</Typography>;
  }
  const now = today();
  // ISO dates sort as text.
  const sorted = [...periods].sort((a, b) => a.start.localeCompare(b.start) || a.end.localeCompare(b.end));
  return (
    <List dense aria-label="Calendrier d’alternance">
      {sorted.map((period) => {
        const current = period.start <= now && now <= period.end;
        return (
          <ListItem key={period.id} aria-current={current ? 'date' : undefined} disableGutters>
            <Chip
              label={PERIOD_LABELS[period.type]}
              color={PERIOD_COLORS[period.type]}
              size="small"
              variant={current ? 'filled' : 'outlined'}
              sx={{ mr: 2, minWidth: 96 }}
            />
            <ListItemText
              primary={`Du ${formatLocalDate(period.start)} au ${formatLocalDate(period.end)}`}
              secondary={current ? 'En cours' : undefined}
            />
          </ListItem>
        );
      })}
    </List>
  );
}
