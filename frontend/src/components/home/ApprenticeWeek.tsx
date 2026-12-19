import { Alert, Chip, CircularProgress, List, ListItem, ListItemText, Typography } from '@mui/material';
import type { ReactNode } from 'react';
import { useApprenticeCalendar } from '../../hooks/useApprenticeFile';
import { useMyApprentice } from '../../hooks/useApprenticeProfile';
import { formatLocalDate } from '../project/formatLocalDate';
import { HomeCard } from './HomeCard';
import { weekOf } from './week';

const PERIOD_LABELS = { CLASS: 'École', COMPANY: 'Entreprise', EXAM: 'Examen' } as const;

function WeekPeriods({ apprenticeId }: { apprenticeId: string }) {
  const calendar = useApprenticeCalendar(apprenticeId);
  if (calendar.isPending) {
    return <CircularProgress size={24} aria-label="Chargement de votre semaine" />;
  }
  if (calendar.isError) {
    return <Alert severity="error">Impossible de charger votre calendrier.</Alert>;
  }
  const { from, to } = weekOf(new Date());
  const thisWeek = calendar.data
    .filter((period) => period.start <= to && period.end >= from)
    .sort((a, b) => a.start.localeCompare(b.start));
  if (thisWeek.length === 0) {
    return <Typography color="text.secondary">Rien n’est prévu cette semaine dans votre calendrier.</Typography>;
  }
  return (
    <List dense disablePadding aria-label="Ma semaine">
      {thisWeek.map((period) => (
        <ListItem key={period.id} disableGutters>
          <Chip label={PERIOD_LABELS[period.type]} size="small" sx={{ mr: 2, minWidth: 96 }} />
          <ListItemText primary={`Du ${formatLocalDate(period.start)} au ${formatLocalDate(period.end)}`} />
        </ListItem>
      ))}
    </List>
  );
}

/** U05 for an apprentice: where they are this week (school, company, exam). */
export function ApprenticeWeek() {
  const mine = useMyApprentice();
  let content: ReactNode;
  if (mine.isPending) {
    content = <CircularProgress size={24} aria-label="Chargement de votre semaine" />;
  } else if (mine.isError) {
    content = <Typography color="text.secondary">Aucune fiche apprenti n’est rattachée à votre compte.</Typography>;
  } else {
    content = <WeekPeriods apprenticeId={mine.data.id} />;
  }
  return (
    <HomeCard title={`Ma semaine du ${formatLocalDate(weekOf(new Date()).from)}`}>{content}</HomeCard>
  );
}

