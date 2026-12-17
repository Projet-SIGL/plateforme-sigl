import { Alert, Container, Typography } from '@mui/material';
import { useState } from 'react';
import { WorkStudyCalendar } from '../components/WorkStudyCalendar';
import { useMyApprentice } from '../hooks/useMyApprentice';
import { useSchedule } from '../hooks/useSchedule';
import { ApiError } from '../services/api/apiClient';
import type { DateRange } from '../types/calendar';

interface SchedulePageProps {
  /** Date shown first; today by default. */
  initialDate?: string;
}

/** « Mon emploi du temps » of the connected apprentice (story P01, route /emploi-du-temps). */
export function SchedulePage({ initialDate }: SchedulePageProps) {
  const [range, setRange] = useState<DateRange>();
  const apprentice = useMyApprentice();
  const schedule = useSchedule(apprentice.data?.id, range);

  let error: string | undefined;
  if (apprentice.error instanceof ApiError && apprentice.error.status === 404) {
    error = 'Aucun dossier d’apprenti n’est rattaché à votre compte. Contactez le responsable RH.';
  } else if (apprentice.isError || schedule.isError) {
    error = 'Impossible de charger votre emploi du temps. Réessayez dans quelques instants.';
  }

  return (
    <Container component="main" maxWidth="lg" sx={{ py: 4 }}>
      <Typography variant="h4" component="h1" gutterBottom>
        Mon emploi du temps
      </Typography>
      {error && (
        <Alert severity="error" sx={{ mb: 2 }}>
          {error}
        </Alert>
      )}
      <WorkStudyCalendar periods={schedule.data ?? []} onRangeChange={setRange} initialDate={initialDate} />
    </Container>
  );
}
