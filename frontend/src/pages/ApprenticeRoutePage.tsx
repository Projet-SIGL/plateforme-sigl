import { Alert, CircularProgress, Container, Stack } from '@mui/material';
import { useParams } from 'react-router';
import { useAuth } from '../hooks/useAuth';
import { useMyApprentice } from '../hooks/useApprenticeProfile';
import { ApprenticeFilePage } from './ApprenticeFilePage';
import { ApprenticePage } from './ApprenticePage';
import { UpcomingPage } from './UpcomingPage';

/** `/apprentis/moi` lets the user menu link to the apprentice's page before their id is known. */
export const MY_APPRENTICE_ID = 'moi';

/** Mounts the apprentice page on `/apprentis/:id`. */
export function ApprenticeRoutePage() {
  const { id = '' } = useParams();
  const { roles } = useAuth();
  const isApprentice = roles.includes('APPRENTICE');
  const readsFiles = roles.includes('HR') || roles.includes('MASTER');
  const mine = useMyApprentice(isApprentice && id === MY_APPRENTICE_ID);

  if (readsFiles && id !== MY_APPRENTICE_ID) {
    return <ApprenticeFilePage key={id} apprenticeId={id} />;
  }
  if (!isApprentice) {
    // The school's view (E01) and the admin's come with their own stories.
    return <UpcomingPage title="Fiche apprenti" />;
  }
  if (id !== MY_APPRENTICE_ID) {
    // The key resets the page state when the user moves from one apprentice to another.
    return <ApprenticePage key={id} apprenticeId={id} />;
  }
  if (mine.isPending) {
    return (
      <Stack sx={{ alignItems: 'center', py: 6 }}>
        <CircularProgress aria-label="Chargement du profil" />
      </Stack>
    );
  }
  if (mine.isError) {
    return (
      <Container component="main" maxWidth="md" sx={{ py: 4 }}>
        <Alert severity="error">
          Aucune fiche apprenti n’est rattachée à votre compte. Contactez le service RH.
        </Alert>
      </Container>
    );
  }
  return <ApprenticePage key={mine.data.id} apprenticeId={mine.data.id} />;
}
