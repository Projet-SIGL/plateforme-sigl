import { Button, Container, Typography } from '@mui/material';
import { Link } from 'react-router';

export function NotFoundPage() {
  return (
    <Container component="main" maxWidth="sm" sx={{ py: 4 }}>
      <Typography variant="h5" component="h1" gutterBottom>
        Page introuvable
      </Typography>
      <Typography gutterBottom>Cette adresse ne correspond à aucune page de la plate-forme.</Typography>
      <Button component={Link} to="/" variant="outlined">
        Retour à l’accueil
      </Button>
    </Container>
  );
}
