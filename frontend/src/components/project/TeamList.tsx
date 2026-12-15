import { List, ListItem, ListItemText, Typography } from '@mui/material';
import type { Team } from '../../types/project';

function memberCount(count: number): string {
  return count <= 1 ? `${count} membre` : `${count} membres`;
}

/**
 * Teams of a project with their member count. The Projets service only returns user account
 * ids, which mean nothing to a reader, so members are listed once a user lookup exists.
 */
export function TeamList({ teams }: { teams: Team[] }) {
  if (teams.length === 0) {
    return <Typography color="text.secondary">Aucune équipe pour le moment.</Typography>;
  }
  return (
    <List disablePadding>
      {teams.map((team) => (
        <ListItem key={team.id} disableGutters>
          <ListItemText primary={team.name} secondary={memberCount(team.memberIds.length)} />
        </ListItem>
      ))}
    </List>
  );
}
