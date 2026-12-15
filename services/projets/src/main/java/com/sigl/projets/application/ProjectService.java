package com.sigl.projets.application;

import static com.sigl.projets.infrastructure.ProjectSpecifications.hasId;
import static com.sigl.projets.infrastructure.ProjectSpecifications.hasStatus;
import static com.sigl.projets.infrastructure.ProjectSpecifications.hasVisibilityLevel;
import static com.sigl.projets.infrastructure.ProjectSpecifications.nameOrDescriptionContains;
import static com.sigl.projets.infrastructure.ProjectSpecifications.visibleTo;

import com.sigl.projets.domain.DuplicateResourceException;
import com.sigl.projets.domain.ForbiddenActionException;
import com.sigl.projets.domain.Milestone;
import com.sigl.projets.domain.Project;
import com.sigl.projets.domain.ProjectStatus;
import com.sigl.projets.domain.VisibilityLevel;
import com.sigl.projets.infrastructure.MilestoneRepository;
import com.sigl.projets.infrastructure.ProjectRepository;
import com.sigl.projets.infrastructure.TeamRepository;
import java.time.LocalDate;
import java.util.List;
import java.util.Set;
import java.util.UUID;
import org.springframework.data.domain.Sort;
import org.springframework.data.jpa.domain.Specification;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

@Service
public class ProjectService {

  public record NewProject(
      String name,
      String description,
      String client,
      LocalDate startDate,
      LocalDate endDate,
      VisibilityLevel visibilityLevel) {}

  /**
   * Who is looking at projects: R8 needs the user, whether they belong to the management and
   * whether they are an apprenticeship master.
   */
  public record Viewer(UUID userId, boolean management, boolean master) {}

  /** Search criteria of story L01; a null criterion does not filter. */
  public record ProjectFilter(String text, ProjectStatus status, VisibilityLevel visibilityLevel) {}

  public record TeamView(UUID id, String name, Set<UUID> memberIds) {}

  public record ProjectDetails(Project project, List<TeamView> teams, List<Milestone> milestones) {}

  /** Same answer for a hidden project and an unknown one, so that nothing leaks (L01). */
  static final String NO_ACCESS = "You do not have access to this project";

  private final ProjectRepository projects;
  private final TeamRepository teams;
  private final MilestoneRepository milestones;
  private final ApprenticeDirectory apprentices;

  public ProjectService(
      ProjectRepository projects,
      TeamRepository teams,
      MilestoneRepository milestones,
      ApprenticeDirectory apprentices) {
    this.projects = projects;
    this.teams = teams;
    this.milestones = milestones;
    this.apprentices = apprentices;
  }

  @Transactional
  public Project create(UUID managerId, NewProject request) {
    Project project =
        Project.create(
            managerId,
            request.name(),
            request.description(),
            request.client(),
            request.startDate(),
            request.endDate(),
            request.visibilityLevel());
    if (projects.existsByNameIgnoreCase(project.getName())) {
      throw new DuplicateResourceException("A project with this name already exists");
    }
    return projects.save(project);
  }

  /** Story L01: the projects the viewer may see (R8) that match the filter. */
  @Transactional(readOnly = true)
  public List<Project> search(Viewer viewer, ProjectFilter filter) {
    return projects.findAll(
        visibleToViewer(viewer)
            .and(nameOrDescriptionContains(filter.text()))
            .and(hasStatus(filter.status()))
            .and(hasVisibilityLevel(filter.visibilityLevel())),
        Sort.by("name"));
  }

  /** Story L01, direct access: the project page, or 403 if R8 hides it or it does not exist. */
  @Transactional(readOnly = true)
  public ProjectDetails details(Viewer viewer, UUID projectId) {
    Project project =
        projects
            .findOne(visibleToViewer(viewer).and(hasId(projectId)))
            .orElseThrow(() -> new ForbiddenActionException(NO_ACCESS));
    List<TeamView> projectTeams =
        teams.findByProjectIdOrderByName(projectId).stream()
            .map(t -> new TeamView(t.getId(), t.getName(), Set.copyOf(t.getMemberIds())))
            .toList();
    return new ProjectDetails(
        project, projectTeams, milestones.findByProjectIdOrderByDueDate(projectId));
  }

  private Specification<Project> visibleToViewer(Viewer viewer) {
    Set<UUID> supervised =
        viewer.master() ? apprentices.apprenticesSupervisedBy(viewer.userId()) : Set.of();
    return visibleTo(viewer.userId(), viewer.management(), supervised);
  }
}
