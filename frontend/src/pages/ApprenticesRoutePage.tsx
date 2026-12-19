import { useAuth } from '../hooks/useAuth';
import { MyApprenticesPage } from './MyApprenticesPage';
import { UpcomingPage } from './UpcomingPage';

/** Mounts the apprentices list on `/apprentis`: the master's list (M01) for now. */
export function ApprenticesRoutePage() {
  const { roles } = useAuth();
  // HR's table (R01) and the school's list (E01) come with their own stories.
  if (roles.includes('MASTER') && !roles.includes('HR')) {
    return <MyApprenticesPage />;
  }
  return <UpcomingPage title="Apprentis" />;
}
