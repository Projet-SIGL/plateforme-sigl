import { Alert, Container, Typography } from '@mui/material';

interface UpcomingPageProps {
  title: string;
}

/** Holds the place of a screen of the navigation tree that no story has delivered yet. */
export function UpcomingPage({ title }: UpcomingPageProps) {
  return (
    <Container component="main" maxWidth="lg" sx={{ py: 4 }}>
      <Typography variant="h4" component="h1" gutterBottom>
        {title}
      </Typography>
      <Alert severity="info">Cet écran arrive dans une prochaine version.</Alert>
    </Container>
  );
}
