import { Alert, Chip, CircularProgress, Container, Paper, Skeleton, Stack, Typography } from '@mui/material';
import { useId, type ReactNode } from 'react';
import { WorkStudyCalendar } from '../components/apprentice/WorkStudyCalendar';
import { formatEmployeeName } from '../components/project/formatEmployeeName';
import { useApprenticeCalendar, useApprenticeFile } from '../hooks/useApprenticeFile';
import { useEmployeeNames } from '../hooks/useEmployeeNames';
import { ApiError } from '../services/api/apiClient';
import type { ApprenticeFile } from '../types/apprentice';

interface ApprenticeFilePageProps {
  /** Apprentice id, read from the route parameter (`/apprentis/:id`) by whoever mounts the page. */
  apprenticeId: string;
}

/** An apprentice the master does not supervise answers 403, an unknown one 404. */
const NOT_ACCESSIBLE_STATUSES = new Set([400, 403, 404]);

function errorMessage(error: Error, what: string): string {
  if (error instanceof ApiError && NOT_ACCESSIBLE_STATUSES.has(error.status)) {
    return `Vous n’avez pas accès à ${what}.`;
  }
  return `Impossible de charger ${what}. Réessayez dans quelques instants.`;
}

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

function Labels({ labels, empty }: { labels: readonly string[]; empty: string }) {
  if (labels.length === 0) {
    return <Typography color="text.secondary">{empty}</Typography>;
  }
  return (
    <Stack direction="row" spacing={1} useFlexGap sx={{ flexWrap: 'wrap' }}>
      {labels.map((label) => (
        <Chip key={label} label={label} size="small" />
      ))}
    </Stack>
  );
}

function MasterName({ masterId }: { masterId: string | null }) {
  const names = useEmployeeNames(masterId ? [masterId] : []);
  if (!masterId) {
    return <Typography color="text.secondary">Aucun maître d’apprentissage désigné</Typography>;
  }
  if (names.isPending) {
    return <Skeleton variant="text" width="30%" aria-label="Chargement du maître d’apprentissage" />;
  }
  const name = names.data?.find((entry) => entry.userId === masterId);
  return <Typography>{name ? formatEmployeeName(name) : 'Nom indisponible'}</Typography>;
}

function Calendar({ apprenticeId }: { apprenticeId: string }) {
  const { data, error, isPending } = useApprenticeCalendar(apprenticeId);
  if (isPending) {
    return <CircularProgress size={24} aria-label="Chargement du calendrier" />;
  }
  if (error) {
    return <Alert severity="error">{errorMessage(error, 'ce calendrier')}</Alert>;
  }
  return <WorkStudyCalendar periods={data} />;
}

function FileContent({ file }: { file: ApprenticeFile }) {
  return (
    <Stack spacing={3}>
      <Stack direction="row" spacing={2} sx={{ alignItems: 'center', flexWrap: 'wrap' }} useFlexGap>
        <Typography variant="h4" component="h1">
          {file.name}
        </Typography>
        {file.archived && <Chip label="Archivé" />}
      </Stack>

      <Section title="Maître d’apprentissage">
        <MasterName masterId={file.masterId} />
      </Section>

      <Section title="Compétences et technologies">
        <Stack spacing={2}>
          <Stack spacing={1}>
            <Typography variant="subtitle2" component="h3">
              Compétences
            </Typography>
            <Labels labels={file.skills} empty="Aucune compétence renseignée" />
          </Stack>
          <Stack spacing={1}>
            <Typography variant="subtitle2" component="h3">
              Technologies
            </Typography>
            <Labels labels={file.technologies} empty="Aucune technologie renseignée" />
          </Stack>
        </Stack>
      </Section>

      <Section title="Calendrier d’alternance">
        <Calendar apprenticeId={file.id} />
      </Section>
    </Stack>
  );
}

/**
 * Apprentice file (story M01): master, profile and work-study calendar, for HR and for the
 * master of this apprentice. The Apprentis service refuses the other masters (403).
 */
export function ApprenticeFilePage({ apprenticeId }: ApprenticeFilePageProps) {
  const { data, error, isPending } = useApprenticeFile(apprenticeId);

  let content: ReactNode;
  if (isPending) {
    content = (
      <Stack sx={{ alignItems: 'center', py: 6 }}>
        <CircularProgress aria-label="Chargement de la fiche" />
      </Stack>
    );
  } else if (error) {
    content = (
      <>
        <Typography variant="h4" component="h1" gutterBottom>
          Fiche apprenti
        </Typography>
        <Alert severity="error">{errorMessage(error, 'cette fiche')}</Alert>
      </>
    );
  } else {
    content = <FileContent file={data} />;
  }

  return (
    <Container component="main" maxWidth="lg" sx={{ py: 4 }}>
      {content}
    </Container>
  );
}
