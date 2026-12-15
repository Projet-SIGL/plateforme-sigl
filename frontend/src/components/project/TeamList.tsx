import { List, ListItem, ListItemText, Typography } from '@mui/material';
import type { Team } from '../../types/project';

function memberCount(count: number): string {
  return count <= 1 ? `${count} membre` : `${count} membres`;
}

/**
 * Teams of a project with their members. Members are shown by user account id: the Projets
 * service returns no names, and no user directory endpoint exists yet.
 */
export function TeamList({ teams }: { teams: Team[] }) {
  if (teams.length === 0) {
    return <Typography color="text.secondary">Aucune équipe pour le moment.</Typography>;
  }
  return (
    <List disablePadding>
      {teams.map((team) => (
        <ListItem key={team.id} disableGutters alignItems="flex-start">
          <ListItemText
            primary={`${team.name} · ${memberCount(team.memberIds.length)}`}
            secondary={team.memberIds.join(', ') || undefined}
          />
        </ListItem>
      ))}
    </List>
  );
}
