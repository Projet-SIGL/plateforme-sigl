import { Container, Typography } from '@mui/material';
import { useAuth } from '../hooks/useAuth';

/** Landing page after login. Its content per role comes with story U05 (#102). */
export function HomePage() {
  const { userName } = useAuth();
  return (
    <Container component="main" maxWidth="lg" sx={{ py: 4 }}>
      <Typography variant="h4" component="h1" gutterBottom>
        {userName ? `Bonjour ${userName}` : 'Bienvenue'}
      </Typography>
      <Typography color="text.secondary">
        Choisissez une rubrique dans le menu pour commencer.
      </Typography>
    </Container>
  );
}
