import { Alert, CircularProgress, Link, List, ListItem, Typography } from '@mui/material';
import { Link as RouterLink } from 'react-router';
import { useApprentices } from '../../hooks/useApprenticeFile';
import { useAuth } from '../../hooks/useAuth';
import { HomeCard } from './HomeCard';

/** U05 for a master: the apprentices they supervise, one click from their file. */
export function MasterApprentices() {
  const { userId } = useAuth();
  const apprentices = useApprentices();
  let content;
  if (apprentices.isPending) {
    content = <CircularProgress size={24} aria-label="Chargement de vos apprentis" />;
  } else if (apprentices.isError) {
    content = <Alert severity="error">Impossible de charger vos apprentis.</Alert>;
  } else {
    const mine = apprentices.data.filter((apprentice) => apprentice.masterId === userId);
    content =
      mine.length === 0 ? (
        <Typography color="text.secondary">Vous n’encadrez aucun apprenti pour le moment.</Typography>
      ) : (
        <List dense disablePadding aria-label="Mes apprentis">
          {mine.map((apprentice) => (
            <ListItem key={apprentice.id} disableGutters>
              <Link component={RouterLink} to={`/apprentis/${apprentice.id}`}>
                {apprentice.name}
              </Link>
            </ListItem>
          ))}
        </List>
      );
  }
  return <HomeCard title="Mes apprentis">{content}</HomeCard>;
}
