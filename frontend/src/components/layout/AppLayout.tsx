import {
  AppBar,
  BottomNavigation,
  BottomNavigationAction,
  Box,
  Button,
  Paper,
  Stack,
  Toolbar,
  Typography,
  useMediaQuery,
  type Theme,
} from '@mui/material';
import { Link, Outlet, useLocation } from 'react-router';
import { useAuth } from '../../hooks/useAuth';
import { ThemeModeToggle } from './ThemeModeToggle';
import { UserMenu } from './UserMenu';
import { activeNavigationPath, navigationItemsFor } from './navigation';

/**
 * Application shell (issue #120): header with the brand, the links allowed for the user's roles,
 * the theme toggle and the account menu. On a phone the links move to a bottom navigation bar.
 */
export function AppLayout() {
  const { roles } = useAuth();
  const { pathname } = useLocation();
  const isPhone = useMediaQuery((theme: Theme) => theme.breakpoints.down('md'));
  const items = navigationItemsFor(roles);
  const activePath = activeNavigationPath(items, pathname);

  return (
    <Box sx={{ minHeight: '100vh', bgcolor: 'background.default' }}>
      <AppBar position="sticky" elevation={0}>
        <Toolbar sx={{ gap: 3 }}>
          <Typography
            component={Link}
            to="/"
            variant="h6"
            sx={{ color: 'inherit', textDecoration: 'none', fontWeight: 500, whiteSpace: 'nowrap' }}
          >
            Plate-forme SIGL
          </Typography>
          {isPhone ? (
            <Box sx={{ flex: 1 }} />
          ) : (
            <Stack component="nav" aria-label="Navigation principale" direction="row" spacing={0.5} sx={{ flex: 1 }}>
              {items.map((item) => {
                const isActive = item.path === activePath;
                return (
                  <Button
                    key={item.path}
                    component={Link}
                    to={item.path}
                    color="inherit"
                    aria-current={isActive ? 'page' : undefined}
                    sx={{
                      textTransform: 'none',
                      fontWeight: isActive ? 500 : 400,
                      opacity: isActive ? 1 : 0.85,
                      bgcolor: isActive ? 'rgba(255, 255, 255, 0.16)' : undefined,
                    }}
                  >
                    {item.label}
                  </Button>
                );
              })}
            </Stack>
          )}
          <ThemeModeToggle />
          <UserMenu />
        </Toolbar>
      </AppBar>

      {/* Bottom padding keeps the end of the page above the bottom navigation bar on a phone. */}
      <Box sx={{ pb: isPhone ? 9 : 0 }}>
        <Outlet />
      </Box>

      {isPhone && (
        <Paper
          component="nav"
          aria-label="Navigation principale"
          elevation={3}
          sx={{ position: 'fixed', bottom: 0, left: 0, right: 0, zIndex: (theme) => theme.zIndex.appBar }}
        >
          <BottomNavigation value={activePath} showLabels>
            {items.map((item) => (
              <BottomNavigationAction
                key={item.path}
                component={Link}
                to={item.path}
                value={item.path}
                label={item.label}
                icon={item.icon}
                aria-current={item.path === activePath ? 'page' : undefined}
              />
            ))}
          </BottomNavigation>
        </Paper>
      )}
    </Box>
  );
}
