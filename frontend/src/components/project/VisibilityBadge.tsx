import GroupsIcon from '@mui/icons-material/Groups';
import LockIcon from '@mui/icons-material/Lock';
import PublicIcon from '@mui/icons-material/Public';
import { Chip } from '@mui/material';
import type { ReactElement } from 'react';
import { VISIBILITY_PALETTE_KEY, type VisibilityLevel } from '../../theme/theme';

const LABELS: Record<VisibilityLevel, string> = {
  INTERNAL_PUBLIC: 'Interne public',
  RESTRICTED: 'Restreint',
  CONFIDENTIAL: 'Confidentiel',
};

const ICONS: Record<VisibilityLevel, ReactElement> = {
  INTERNAL_PUBLIC: <PublicIcon />,
  RESTRICTED: <GroupsIcon />,
  CONFIDENTIAL: <LockIcon />,
};

/** Solid visibility badge of a project header: colour, icon and label (style guide, WCAG 1.4.1). */
export function VisibilityBadge({ level }: { level: VisibilityLevel }) {
  const paletteKey = VISIBILITY_PALETTE_KEY[level];
  return (
    <Chip
      icon={ICONS[level]}
      label={LABELS[level]}
      sx={(theme) => {
        // `vars` is only typed as optional: the SIGL theme always enables CSS variables.
        const colors = (theme.vars?.palette ?? theme.palette).visibility[paletteKey];
        return {
          bgcolor: colors.main,
          color: colors.contrastText,
          '& .MuiChip-icon': { color: 'inherit' },
        };
      }}
    />
  );
}
