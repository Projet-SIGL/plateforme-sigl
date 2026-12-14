import { Box, CircularProgress, Container, Typography } from '@mui/material';
import { lazy, Suspense } from 'react';
import { Route, Routes } from 'react-router';
import { ProtectedRoute } from './components/ProtectedRoute';

// FullCalendar doubles the bundle: load it only when an apprentice opens the page.
const SchedulePage = lazy(() =>
  import('./pages/SchedulePage').then((module) => ({ default: module.SchedulePage })),
);

function HomePage() {
  return (
    <Container component="main" maxWidth="lg" sx={{ py: 4 }}>
      <Typography variant="h4" component="h1">
        Plateforme SIGL
      </Typography>
    </Container>
  );
}

function PageLoader() {
  return (
    <Box sx={{ display: 'flex', justifyContent: 'center', py: 8 }}>
      <CircularProgress aria-label="Chargement de la page" />
    </Box>
  );
}

/** Routes of the navigation tree (Part 1 §6); the router itself is provided by `main.tsx`. */
export function App() {
  return (
    <Routes>
      <Route path="/" element={<HomePage />} />
      <Route
        path="/emploi-du-temps"
        element={
          <ProtectedRoute allowedRoles={['APPRENTICE']}>
            <Suspense fallback={<PageLoader />}>
              <SchedulePage />
            </Suspense>
          </ProtectedRoute>
        }
      />
    </Routes>
  );
}
