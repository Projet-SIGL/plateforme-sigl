import { Container, Stack, Typography } from '@mui/material';
import { ApprenticeWeek } from '../components/home/ApprenticeWeek';
import { HomeCard } from '../components/home/HomeCard';
import { ManagerMilestones } from '../components/home/ManagerMilestones';
import { MasterApprentices } from '../components/home/MasterApprentices';
import { PortfolioAlerts } from '../components/home/PortfolioAlerts';
import { useAuth } from '../hooks/useAuth';

/**
 * Landing page after login (story U05): what awaits the user, per role. A user with several
 * roles gets the blocks of each of them.
 */
export function HomePage() {
  const { userName, roles } = useAuth();
  const has = (role: (typeof roles)[number]) => roles.includes(role);
  const blocks = [
    has('APPRENTICE') && <ApprenticeWeek key="apprentice" />,
    has('PROJECT_MANAGER') && <ManagerMilestones key="manager" />,
    has('MASTER') && <MasterApprentices key="master" />,
    (has('HR') || has('MANAGEMENT')) && <PortfolioAlerts key="alerts" />,
    has('SCHOOL') && (
      <HomeCard key="school" title="Fiches transmises">
        <Typography color="text.secondary">Les fiches de synthèse transmises par l’entreprise apparaîtront ici.</Typography>
      </HomeCard>
    ),
  ].filter(Boolean);

  return (
    <Container component="main" maxWidth="lg" sx={{ py: 4 }}>
      <Typography variant="h4" component="h1" gutterBottom>
        {userName ? `Bonjour ${userName}` : 'Bienvenue'}
      </Typography>
      {blocks.length === 0 ? (
        <Typography color="text.secondary">Choisissez une rubrique dans le menu pour commencer.</Typography>
      ) : (
        <Stack spacing={3}>{blocks}</Stack>
      )}
    </Container>
  );
}
