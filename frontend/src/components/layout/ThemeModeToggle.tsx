import DarkModeOutlined from '@mui/icons-material/DarkModeOutlined';
import LightModeOutlined from '@mui/icons-material/LightModeOutlined';
import { IconButton, Tooltip, useColorScheme } from '@mui/material';

/**
 * Switches between the light and dark schemes of the theme. The first visit follows the
 * operating system (`defaultMode="system"`); MUI stores the user's choice in localStorage.
 */
export function ThemeModeToggle() {
  const { mode, systemMode, setMode } = useColorScheme();
  const currentMode = mode === 'system' ? systemMode : mode;
  const isDark = currentMode === 'dark';
  const label = isDark ? 'Passer en mode clair' : 'Passer en mode sombre';

  return (
    <Tooltip title={label}>
      <IconButton color="inherit" aria-label={label} onClick={() => setMode(isDark ? 'light' : 'dark')}>
        {isDark ? <LightModeOutlined /> : <DarkModeOutlined />}
      </IconButton>
    </Tooltip>
  );
}
