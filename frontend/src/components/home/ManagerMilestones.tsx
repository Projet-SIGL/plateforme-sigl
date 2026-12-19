import { Alert, Chip, CircularProgress, Link, List, ListItem, ListItemText, Typography } from '@mui/material';
import { useQueries, useQuery } from '@tanstack/react-query';
import { Link as RouterLink } from 'react-router';
import { useApiClient } from '../../hooks/useApiClient';
import { useAuth } from '../../hooks/useAuth';
import { projectDetailsPath } from '../../hooks/useProjectDetails';
import type { Project, ProjectDetails } from '../../types/project';
import { isoLocalDate } from '../dashboard/period';
import { formatLocalDate } from '../project/formatLocalDate';
import { HomeCard } from './HomeCard';
import { addDays } from './week';

/** Milestones due within this many days count as close. */
export const CLOSE_MILESTONE_DAYS = 14;

const FINISHED = new Set(['CLOSED', 'ARCHIVED']);

/** U05 for a project manager: the milestones of their projects that are late or due soon. */
export function ManagerMilestones() {
  const { userId } = useAuth();
  const request = useApiClient();
  const projects = useQuery({ queryKey: ['projets', 'liste'], queryFn: () => request<Project[]>('/projets') });
  const mine = (projects.data ?? []).filter(
    (project) => project.projectManagerId === userId && !FINISHED.has(project.status),
  );
  const details = useQueries({
    queries: mine.map((project) => ({
      queryKey: ['projets', project.id],
      queryFn: () => request<ProjectDetails>(projectDetailsPath(project.id)),
    })),
  });

  const today = isoLocalDate(new Date());
  const limit = addDays(today, CLOSE_MILESTONE_DAYS);
  const milestones = details
    .flatMap((query) =>
      query.data
        ? query.data.milestones
            .filter((milestone) => milestone.reachedAt === null && milestone.dueDate <= limit)
            .map((milestone) => ({ ...milestone, project: query.data.project }))
        : [],
    )
    .sort((a, b) => a.dueDate.localeCompare(b.dueDate));

  let content;
  if (projects.isPending || details.some((query) => query.isPending)) {
    content = <CircularProgress size={24} aria-label="Chargement de vos jalons" />;
  } else if (projects.isError || details.some((query) => query.isError)) {
    content = <Alert severity="error">Impossible de charger les jalons de vos projets.</Alert>;
  } else if (milestones.length === 0) {
    content = (
      <Typography color="text.secondary">
        Aucun jalon en retard ni prévu dans les {CLOSE_MILESTONE_DAYS} prochains jours.
      </Typography>
    );
  } else {
    content = (
      <List dense disablePadding aria-label="Mes jalons">
        {milestones.map((milestone) => (
          <ListItem key={milestone.id} disableGutters>
            <ListItemText
              primary={milestone.label}
              secondary={
                <>
                  <Link component={RouterLink} to={`/projets/${milestone.project.id}`}>
                    {milestone.project.name}
                  </Link>
                  {` · prévu le ${formatLocalDate(milestone.dueDate)}`}
                </>
              }
            />
            {milestone.dueDate < today && <Chip label="En retard" color="error" size="small" />}
          </ListItem>
        ))}
      </List>
    );
  }
  return <HomeCard title="Mes jalons proches ou en retard">{content}</HomeCard>;
}
