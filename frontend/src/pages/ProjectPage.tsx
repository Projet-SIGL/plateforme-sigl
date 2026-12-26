import { Alert, CircularProgress, Container, Paper, Skeleton, Stack, Typography } from '@mui/material';
import { useId, type ReactNode } from 'react';
import { MilestoneList } from '../components/project/MilestoneList';
import { ProjectStatusChip } from '../components/project/ProjectStatusChip';
import { TeamGanttChart } from '../components/project/TeamGanttChart';
import { TeamList, type MemberNames } from '../components/project/TeamList';
import { VisibilityBadge } from '../components/project/VisibilityBadge';
import { formatEmployeeName } from '../components/project/formatEmployeeName';
import { formatLocalDate } from '../components/project/formatLocalDate';
import { useAuth } from '../hooks/useAuth';
import { useEmployeeNames } from '../hooks/useEmployeeNames';
import { useProjectDetails } from '../hooks/useProjectDetails';
import { ApiError } from '../services/api/apiClient';
import type { ProjectDetails } from '../types/project';

interface ProjectPageProps {
  /** Project id, read from the route parameter (`/projets/:id`) by whoever mounts the page. */
  projectId: string;
}

function Section({ title, children }: { title: string; children: ReactNode }) {
  const headingId = useId();
  return (
    <Paper component="section" variant="outlined" sx={{ p: 3 }} aria-labelledby={headingId}>
      <Typography id={headingId} variant="h6" component="h2" gutterBottom>
        {title}
      </Typography>
      {children}
    </Paper>
  );
}

/**
 * R7 (school only), R8 (hidden project) and an unknown id all answer 403; a malformed id
 * answers 400. Retrying cannot change any of these, so they share the access message.
 */
const NOT_ACCESSIBLE_STATUSES = new Set([400, 403, 404]);

function errorMessage(error: Error): string {
  if (error instanceof ApiError && NOT_ACCESSIBLE_STATUSES.has(error.status)) {
    return 'Vous n’avez pas accès à ce projet.';
  }
  return 'Impossible de charger ce projet. Réessayez dans quelques instants.';
}

function ProjectManager({ projectManagerId, memberNames }: { projectManagerId: string; memberNames: MemberNames }) {
  if (memberNames.status === 'pending') {
    return <Skeleton variant="text" width="30%" aria-label="Chargement du chef de projet" />;
  }
  if (memberNames.status === 'error') {
    return <Typography color="text.secondary">Nom indisponible</Typography>;
  }
  const manager = memberNames.names.find((name) => name.userId === projectManagerId);
  if (!manager) {
    // The lookup worked but the account is gone, as for team members.
    return <Typography color="text.secondary">Compte introuvable</Typography>;
  }
  return <Typography>{formatEmployeeName(manager)}</Typography>;
}

function ProjectContent({ details }: { details: ProjectDetails }) {
  const { project, teams, milestones } = details;
  const isProjectManager = useAuth().roles.includes('PROJECT_MANAGER');
  // One lookup for the manager and every member, so the page makes a single extra call.
  const namesQuery = useEmployeeNames([project.projectManagerId, ...teams.flatMap((team) => team.memberIds)]);
  const memberNames: MemberNames = namesQuery.isPending
    ? { status: 'pending' }
    : namesQuery.isError
      ? { status: 'error' }
      : { status: 'success', names: namesQuery.data };
  return (
    <Stack spacing={3}>
      <Stack spacing={1}>
        <Typography variant="h4" component="h1">
          {project.name}
        </Typography>
        <Stack direction="row" spacing={1} useFlexGap sx={{ flexWrap: 'wrap' }}>
          <VisibilityBadge level={project.visibilityLevel} />
          <ProjectStatusChip status={project.status} />
        </Stack>
        <Typography color="text.secondary">
          Client : {project.client} · du {formatLocalDate(project.startDate)} au {formatLocalDate(project.endDate)}
        </Typography>
        <Typography sx={{ whiteSpace: 'pre-line' }}>{project.description}</Typography>
      </Stack>

      <Section title="Chef de projet">
        <ProjectManager projectManagerId={project.projectManagerId} memberNames={memberNames} />
      </Section>

      <Section title="Équipes">
        {memberNames.status === 'error' && (
          <Alert severity="warning" sx={{ mb: 2 }}>
            Les noms des membres n’ont pas pu être chargés. Réessayez dans quelques instants.
          </Alert>
        )}
        <TeamList teams={teams} memberNames={memberNames} />
      </Section>

      <Section title="Jalons">
        <MilestoneList milestones={milestones} />
      </Section>

      {/* Story C15: the Projets service only answers the manager of this project. */}
      {isProjectManager && <TeamGanttChart projectId={project.id} />}
    </Stack>
  );
}

/**
 * Project page (story P04): header, project manager, teams and milestones from the Projets
 * service, with people's names from the Apprentis service (`GET /api/employes`). The page
 * takes the project id as a prop so that the router can mount it on `/projets/:id` without
 * the page depending on React Router.
 */
export function ProjectPage({ projectId }: ProjectPageProps) {
  const { data, error, isPending } = useProjectDetails(projectId);

  let content: ReactNode;
  if (isPending) {
    content = (
      <Stack sx={{ alignItems: 'center', py: 6 }}>
        <CircularProgress aria-label="Chargement du projet" />
      </Stack>
    );
  } else if (error) {
    content = (
      <>
        <Typography variant="h4" component="h1" gutterBottom>
          Projet
        </Typography>
        <Alert severity="error">{errorMessage(error)}</Alert>
      </>
    );
  } else {
    content = <ProjectContent details={data} />;
  }

  return (
    <Container component="main" maxWidth="lg" sx={{ py: 4 }}>
      {content}
    </Container>
  );
}
