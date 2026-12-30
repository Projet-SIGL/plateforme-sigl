import CheckCircleIcon from '@mui/icons-material/CheckCircle';
import FlagIcon from '@mui/icons-material/OutlinedFlag';
import { List, ListItem, ListItemIcon, ListItemText, Typography } from '@mui/material';
import type { Milestone } from '../../types/project';
import { formatLocalDate } from './formatLocalDate';

/** Milestones in the order the service sends them (due date). */
export function MilestoneList({ milestones }: { milestones: Milestone[] }) {
  if (milestones.length === 0) {
    return <Typography color="text.secondary">Aucun jalon pour le moment.</Typography>;
  }
  return (
    <List disablePadding>
      {milestones.map((milestone) => (
        <ListItem key={milestone.id} disableGutters>
          <ListItemIcon sx={{ minWidth: 36 }}>
            {milestone.reachedAt ? <CheckCircleIcon color="success" /> : <FlagIcon color="action" />}
          </ListItemIcon>
          <ListItemText
            primary={milestone.label}
            secondary={
              milestone.reachedAt
                ? `Atteint le ${formatLocalDate(milestone.reachedAt)} (prévu le ${formatLocalDate(milestone.dueDate)})`
                : `Prévu le ${formatLocalDate(milestone.dueDate)}`
            }
          />
        </ListItem>
      ))}
    </List>
  );
}
