import CheckCircleIcon from '@mui/icons-material/CheckCircle';
import EditNoteIcon from '@mui/icons-material/EditNote';
import Inventory2Icon from '@mui/icons-material/Inventory2';
import PauseCircleIcon from '@mui/icons-material/PauseCircle';
import PlayCircleIcon from '@mui/icons-material/PlayCircle';
import { Chip, type ChipProps } from '@mui/material';
import type { ReactElement } from 'react';
import type { ProjectStatus } from '../../types/project';

interface StatusDisplay {
  label: string;
  icon: ReactElement;
  color: ChipProps['color'];
}

const DISPLAY: Record<ProjectStatus, StatusDisplay> = {
  DRAFT: { label: 'Brouillon', icon: <EditNoteIcon />, color: 'default' },
  IN_PROGRESS: { label: 'En cours', icon: <PlayCircleIcon />, color: 'info' },
  SUSPENDED: { label: 'Suspendu', icon: <PauseCircleIcon />, color: 'warning' },
  CLOSED: { label: 'Clôturé', icon: <CheckCircleIcon />, color: 'success' },
  ARCHIVED: { label: 'Archivé', icon: <Inventory2Icon />, color: 'default' },
};

export function ProjectStatusChip({ status }: { status: ProjectStatus }) {
  const { label, icon, color } = DISPLAY[status];
  return <Chip icon={icon} label={label} color={color} variant="outlined" />;
}
