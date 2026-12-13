package com.sigl.projets.application;

import static com.sigl.projets.infrastructure.ProjectSpecifications.hasId;
import static com.sigl.projets.infrastructure.ProjectSpecifications.hasStatus;
import static com.sigl.projets.infrastructure.ProjectSpecifications.nameOrDescriptionContains;
import static com.sigl.projets.infrastructure.ProjectSpecifications.visibleTo;

import com.sigl.projets.domain.DuplicateNameException;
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

  /** Who is looking at projects: R8 needs the user and whether they belong to the management. */
  public record Viewer(UUID userId, boolean management) {}

  public record TeamView(UUID id, String name, Set<UUID> memberIds) {}

  public record ProjectDetails(Project project, List<TeamView> teams, List<Milestone> milestones) {}

  /** Same answer for a hidden project and an unknown one, so that nothing leaks (L01). */
  static final String NO_ACCESS = "You do not have access to this project";

  private final ProjectRepository projects;
  private final TeamRepository teams;
  private final MilestoneRepository milestones;

  public ProjectService(
      ProjectRepository projects, TeamRepository teams, MilestoneRepository milestones) {
    this.projects = projects;
    this.teams = teams;
    this.milestones = milestones;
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
      throw new DuplicateNameException("A project with this name already exists");
    }
    return projects.save(project);
  }

  /** Story L01: the projects the viewer may see (R8) whose name or description contains text. */
  @Transactional(readOnly = true)
  public List<Project> search(Viewer viewer, String text, ProjectStatus status) {
    return projects.findAll(
        visibleTo(viewer.userId(), viewer.management())
            .and(nameOrDescriptionContains(text))
            .and(hasStatus(status)),
        Sort.by("name"));
  }

  /** Story L01, direct access: the project page, or 403 if R8 hides it or it does not exist. */
  @Transactional(readOnly = true)
  public ProjectDetails details(Viewer viewer, UUID projectId) {
    Project project =
        projects
            .findOne(visibleTo(viewer.userId(), viewer.management()).and(hasId(projectId)))
            .orElseThrow(() -> new ForbiddenActionException(NO_ACCESS));
    List<TeamView> projectTeams =
        teams.findByProjectIdOrderByName(projectId).stream()
            .map(t -> new TeamView(t.getId(), t.getName(), Set.copyOf(t.getMemberIds())))
            .toList();
    return new ProjectDetails(
        project, projectTeams, milestones.findByProjectIdOrderByDueDate(projectId));
  }
}
