import { Alert, CircularProgress, Container, Paper, Stack, Typography } from '@mui/material';
import type { ReactNode } from 'react';
import { ProfileSkillsForm } from '../components/apprentice/ProfileSkillsForm';
import { useApprenticeProfile } from '../hooks/useApprenticeProfile';
import { ApiError } from '../services/api/apiClient';

interface ApprenticePageProps {
  /** Apprentice id, read from the route parameter (`/apprentis/:id`) by whoever mounts the page. */
  apprenticeId: string;
}

/** Another apprentice's id answers 403, a malformed id 400: retrying changes neither. */
const NOT_ACCESSIBLE_STATUSES = new Set([400, 403, 404]);

function errorMessage(error: Error): string {
  if (error instanceof ApiError && NOT_ACCESSIBLE_STATUSES.has(error.status)) {
    return 'Vous n’avez pas accès à ce profil.';
  }
  return 'Impossible de charger le profil. Réessayez dans quelques instants.';
}

/**
 * Apprentice page as the apprentice sees it: their profile (story P02). The file and the
 * work-study calendar that HR and masters read come with story M01.
 */
export function ApprenticePage({ apprenticeId }: ApprenticePageProps) {
  const { data, error, isPending } = useApprenticeProfile(apprenticeId);

  let content: ReactNode;
  if (isPending) {
    content = (
      <Stack sx={{ alignItems: 'center', py: 6 }}>
        <CircularProgress aria-label="Chargement du profil" />
      </Stack>
    );
  } else if (error) {
    content = <Alert severity="error">{errorMessage(error)}</Alert>;
  } else {
    content = (
      <Paper component="section" variant="outlined" sx={{ p: 3 }} aria-labelledby="profile-heading">
        <Typography id="profile-heading" variant="h6" component="h2" gutterBottom>
          Compétences et technologies
        </Typography>
        <Typography color="text.secondary" sx={{ mb: 2 }}>
          Les chefs de projet s’appuient sur ces informations pour vous proposer des projets.
        </Typography>
        <ProfileSkillsForm profile={data} />
      </Paper>
    );
  }

  return (
    <Container component="main" maxWidth="md" sx={{ py: 4 }}>
      <Typography variant="h4" component="h1" gutterBottom>
        Mon profil
      </Typography>
      {content}
    </Container>
  );
}
