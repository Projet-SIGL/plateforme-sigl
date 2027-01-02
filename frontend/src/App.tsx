import { lazy, Suspense, type ReactNode } from 'react';
import { Box, CircularProgress } from '@mui/material';
import { Navigate, Route, Routes } from 'react-router';
import { ProtectedRoute } from './components/ProtectedRoute';
import { AppLayout } from './components/layout/AppLayout';
import { HomePage } from './pages/HomePage';
import { NotFoundPage } from './pages/NotFoundPage';
import { UpcomingPage } from './pages/UpcomingPage';
import { ROUTE_ROLES } from './routes/routeRoles';
import type { Role } from './types/role';

// Screens are loaded on first visit so that the main bundle stays the shell only.
const ProjectRoutePage = lazy(() =>
  import('./pages/ProjectRoutePage').then((module) => ({ default: module.ProjectRoutePage })),
);
const NotificationPreferencesPage = lazy(() =>
  import('./pages/NotificationPreferencesPage').then((module) => ({
    default: module.NotificationPreferencesPage,
  })),
);

const pageFallback = (
  <Box sx={{ display: 'flex', justifyContent: 'center', py: 8 }}>
    <CircularProgress aria-label="Chargement de la page" />
  </Box>
);

function guarded(allowedRoles: readonly Role[], page: ReactNode) {
  return (
    <ProtectedRoute allowedRoles={allowedRoles}>
      <Suspense fallback={pageFallback}>{page}</Suspense>
    </ProtectedRoute>
  );
}

/**
 * Routes of the navigation tree (Part 1 §6). Every page needs a session; each route then
 * checks the roles allowed by the access rights matrix (Part 2 §6).
 */
export function App() {
  return (
    <Routes>
      <Route
        element={
          <ProtectedRoute>
            <AppLayout />
          </ProtectedRoute>
        }
      >
        <Route index element={<HomePage />} />
        {/* Keycloak owns the login page: a user who reaches /login is already signed in. */}
        <Route path="login" element={<Navigate to="/" replace />} />
        <Route
          path="emploi-du-temps"
          element={guarded(ROUTE_ROLES.schedule, <UpcomingPage title="Mon emploi du temps" />)}
        />
        <Route path="projets">
          <Route index element={guarded(ROUTE_ROLES.projects, <UpcomingPage title="Projets" />)} />
          <Route path=":id" element={guarded(ROUTE_ROLES.projects, <ProjectRoutePage />)} />
          <Route
            path=":id/affecter"
            element={guarded(ROUTE_ROLES.projectAssignment, <UpcomingPage title="Positionner un apprenti" />)}
          />
          <Route
            path=":id/reunions"
            element={guarded(ROUTE_ROLES.projectMeetings, <UpcomingPage title="Réunions et documents" />)}
          />
        </Route>
        <Route path="apprentis">
          <Route index element={guarded(ROUTE_ROLES.apprentices, <UpcomingPage title="Apprentis" />)} />
          <Route
            path=":id"
            element={guarded(ROUTE_ROLES.apprenticeDetails, <UpcomingPage title="Fiche apprenti" />)}
          />
          <Route
            path=":id/evaluations"
            element={guarded(ROUTE_ROLES.apprenticeAppraisals, <UpcomingPage title="Appréciations" />)}
          />
        </Route>
        <Route
          path="tableau-de-bord"
          element={guarded(ROUTE_ROLES.dashboard, <UpcomingPage title="Tableau de bord RH / direction" />)}
        />
        {/* Open to every signed-in user, whatever their role. */}
        <Route
          path="notifications/preferences"
          element={
            <Suspense fallback={pageFallback}>
              <NotificationPreferencesPage />
            </Suspense>
          }
        />
        <Route path="*" element={<NotFoundPage />} />
      </Route>
    </Routes>
  );
}
