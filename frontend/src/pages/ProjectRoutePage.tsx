import { useParams } from 'react-router';
import { ProjectPage } from './ProjectPage';

/** Mounts the project page on `/projets/:id`. */
export function ProjectRoutePage() {
  const { id = '' } = useParams();
  // The key resets the page state when the user moves from one project to another.
  return <ProjectPage key={id} projectId={id} />;
}
