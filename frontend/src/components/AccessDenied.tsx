import { Container, Typography } from '@mui/material';

export function AccessDenied() {
  return (
    <Container component="main" maxWidth="sm" sx={{ py: 4 }}>
      <Typography variant="h5" component="h1" gutterBottom>
        Accès refusé
      </Typography>
      <Typography>Votre rôle ne vous permet pas d’accéder à cette page.</Typography>
    </Container>
  );
}
