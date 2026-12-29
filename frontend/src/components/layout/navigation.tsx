import AssessmentOutlined from '@mui/icons-material/AssessmentOutlined';
import CalendarMonthOutlined from '@mui/icons-material/CalendarMonthOutlined';
import FolderOutlined from '@mui/icons-material/FolderOutlined';
import HomeOutlined from '@mui/icons-material/HomeOutlined';
import MonitorHeartOutlined from '@mui/icons-material/MonitorHeartOutlined';
import SchoolOutlined from '@mui/icons-material/SchoolOutlined';
import { matchPath } from 'react-router';
import type { ReactElement } from 'react';
import { hasAnyRole, ROUTE_ROLES } from '../../routes/routeRoles';
import type { Role } from '../../types/role';

export interface NavigationItem {
  label: string;
  path: string;
  icon: ReactElement;
  /** Omitted for a link every authenticated user can open. */
  allowedRoles?: readonly Role[];
}

/** Top-level entries of the navigation tree (Part 1 §6), in the order of the mock-ups. */
export const NAVIGATION_ITEMS: readonly NavigationItem[] = [
  { label: 'Accueil', path: '/', icon: <HomeOutlined /> },
  {
    label: 'Emploi du temps',
    path: '/emploi-du-temps',
    icon: <CalendarMonthOutlined />,
    allowedRoles: ROUTE_ROLES.schedule,
  },
  { label: 'Projets', path: '/projets', icon: <FolderOutlined />, allowedRoles: ROUTE_ROLES.projects },
  { label: 'Apprentis', path: '/apprentis', icon: <SchoolOutlined />, allowedRoles: ROUTE_ROLES.apprentices },
  { label: 'Supervision', path: '/supervision', icon: <MonitorHeartOutlined />, allowedRoles: ROUTE_ROLES.supervision },
  {
    label: 'Tableau de bord',
    path: '/tableau-de-bord',
    icon: <AssessmentOutlined />,
    allowedRoles: ROUTE_ROLES.dashboard,
  },
];

export function navigationItemsFor(roles: readonly Role[]): NavigationItem[] {
  return NAVIGATION_ITEMS.filter((item) => !item.allowedRoles || hasAnyRole(roles, item.allowedRoles));
}

/** The item whose section holds the current page: `/projets/42/affecter` belongs to Projets. */
export function activeNavigationPath(items: readonly NavigationItem[], pathname: string): string | false {
  const active = items.find((item) =>
    matchPath({ path: item.path, end: item.path === '/' }, pathname),
  );
  return active ? active.path : false;
}
