import { List, ListItem, ListItemText, Skeleton, Stack, Typography } from '@mui/material';
import type { EmployeeName } from '../../types/employee';
import type { Team } from '../../types/project';
import { formatEmployeeName } from './formatEmployeeName';

/** State of the name lookup shared by the whole page, so that each team does not fetch its own. */
export type MemberNames =
  | { status: 'pending' }
  | { status: 'error' }
  | { status: 'success'; names: EmployeeName[] };

function memberCount(count: number): string {
  return count <= 1 ? `${count} membre` : `${count} membres`;
}

function unknownCount(count: number): string {
  return count === 1 ? '1 compte introuvable' : `${count} comptes introuvables`;
}

function Members({ team, memberNames }: { team: Team; memberNames: MemberNames }) {
  if (team.memberIds.length === 0 || memberNames.status === 'error') {
    return null;
  }
  if (memberNames.status === 'pending') {
    return <Skeleton variant="text" width="40%" aria-label={`Chargement des membres de ${team.name}`} />;
  }
  const memberIds = new Set(team.memberIds);
  // The lookup result is already sorted by name; filtering it keeps that order.
  const members = memberNames.names.filter((name) => memberIds.has(name.userId));
  const unknown = memberIds.size - members.length;
  return (
    <List dense disablePadding aria-label={`Membres de ${team.name}`} sx={{ pl: 2 }}>
      {members.map((member) => (
        <ListItem key={member.userId} disableGutters>
          <ListItemText primary={formatEmployeeName(member)} />
        </ListItem>
      ))}
      {unknown > 0 && (
        <ListItem disableGutters>
          <ListItemText secondary={unknownCount(unknown)} />
        </ListItem>
      )}
    </List>
  );
}

/**
 * Teams of a project with their members by name. Account ids mean nothing to a reader, so
 * they are never shown: when names cannot be loaded, the member count stays alone.
 */
export function TeamList({ teams, memberNames }: { teams: Team[]; memberNames: MemberNames }) {
  if (teams.length === 0) {
    return <Typography color="text.secondary">Aucune équipe pour le moment.</Typography>;
  }
  return (
    <Stack spacing={1}>
      {teams.map((team) => (
        <div key={team.id}>
          <Typography component="h3" variant="subtitle1">
            {team.name}
          </Typography>
          <Typography variant="body2" color="text.secondary">
            {memberCount(team.memberIds.length)}
          </Typography>
          <Members team={team} memberNames={memberNames} />
        </div>
      ))}
    </Stack>
  );
}
