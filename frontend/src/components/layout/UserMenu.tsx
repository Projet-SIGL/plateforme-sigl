import Logout from '@mui/icons-material/Logout';
import PersonOutlined from '@mui/icons-material/PersonOutlined';
import { Avatar, Box, ButtonBase, ListItemIcon, Menu, MenuItem, Typography } from '@mui/material';
import { useId, useState } from 'react';
import { useNavigate } from 'react-router';
import { useAuth } from '../../hooks/useAuth';
import { ROLE_LABELS } from '../../types/role';

function initials(name: string): string {
  return name
    .split(/\s+/)
    .filter(Boolean)
    .slice(0, 2)
    .map((part) => part[0].toUpperCase())
    .join('');
}

/** Name and roles of the signed-in user, with the logout action (mock-up header). */
export function UserMenu() {
  const { userName, roles, logout } = useAuth();
  const navigate = useNavigate();
  const [anchor, setAnchor] = useState<HTMLElement | null>(null);
  const menuId = useId();
  const displayName = userName ?? 'Utilisateur';
  const roleText = roles.map((role) => ROLE_LABELS[role]).join(', ');

  return (
    <>
      <ButtonBase
        aria-label={`Compte de ${displayName}`}
        aria-haspopup="menu"
        aria-controls={anchor ? menuId : undefined}
        aria-expanded={anchor ? 'true' : undefined}
        onClick={(event) => setAnchor(event.currentTarget)}
        sx={{ borderRadius: 2, px: 1, py: 0.5, gap: 1.5, color: 'inherit', textAlign: 'left' }}
      >
        <Avatar sx={{ width: 36, height: 36, fontSize: 15, bgcolor: 'background.paper', color: 'primary.main' }}>{initials(displayName)}</Avatar>
        <Box sx={{ display: { xs: 'none', md: 'block' } }}>
          <Typography variant="body2" sx={{ fontWeight: 500, lineHeight: 1.3 }}>
            {displayName}
          </Typography>
          {roleText && (
            <Typography variant="caption" sx={{ opacity: 0.85, lineHeight: 1.3 }}>
              {roleText}
            </Typography>
          )}
        </Box>
      </ButtonBase>
      <Menu id={menuId} anchorEl={anchor} open={anchor !== null} onClose={() => setAnchor(null)}>
        <Box sx={{ px: 2, py: 1, display: { md: 'none' } }}>
          <Typography variant="body2" sx={{ fontWeight: 500 }}>
            {displayName}
          </Typography>
          <Typography variant="caption" color="text.secondary">
            {roleText}
          </Typography>
        </Box>
        {roles.includes('APPRENTICE') && (
          <MenuItem
            onClick={() => {
              setAnchor(null);
              void navigate('/apprentis/moi');
            }}
          >
            <ListItemIcon>
              <PersonOutlined fontSize="small" />
            </ListItemIcon>
            Mon profil
          </MenuItem>
        )}
        <MenuItem
          onClick={() => {
            setAnchor(null);
            void logout();
          }}
        >
          <ListItemIcon>
            <Logout fontSize="small" />
          </ListItemIcon>
          Se déconnecter
        </MenuItem>
      </Menu>
    </>
  );
}
