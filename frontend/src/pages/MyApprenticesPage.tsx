import {
  Alert,
  CircularProgress,
  Container,
  List,
  ListItemButton,
  ListItemText,
  Paper,
  Stack,
  Typography,
} from '@mui/material';
import type { ReactNode } from 'react';
import { Link } from 'react-router';
import { useApprentices } from '../hooks/useApprenticeFile';
import { useAuth } from '../hooks/useAuth';

/**
 * The apprentices a master supervises (story M01). The service lists every apprentice still
 * followed; the page keeps those whose master is the signed-in account.
 */
export function MyApprenticesPage() {
  const { userId } = useAuth();
  const { data, error, isPending } = useApprentices();

  let content: ReactNode;
  if (isPending) {
    content = (
      <Stack sx={{ alignItems: 'center', py: 6 }}>
        <CircularProgress aria-label="Chargement des apprentis" />
      </Stack>
    );
  } else if (error) {
    content = <Alert severity="error">Impossible de charger vos apprentis. Réessayez dans quelques instants.</Alert>;
  } else {
    const mine = userId ? data.filter((apprentice) => apprentice.masterId === userId) : [];
    content =
      mine.length === 0 ? (
        <Alert severity="info">Vous n’encadrez aucun apprenti pour le moment.</Alert>
      ) : (
        <Paper variant="outlined">
          <List aria-label="Mes apprentis">
            {mine.map((apprentice) => (
              <ListItemButton key={apprentice.id} component={Link} to={`/apprentis/${apprentice.id}`}>
                <ListItemText primary={apprentice.name} />
              </ListItemButton>
            ))}
          </List>
        </Paper>
      );
  }

  return (
    <Container component="main" maxWidth="md" sx={{ py: 4 }}>
      <Typography variant="h4" component="h1" gutterBottom>
        Mes apprentis
      </Typography>
      {content}
    </Container>
  );
}
