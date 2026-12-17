package com.sigl.projets.application;

import com.sigl.projets.domain.ForbiddenActionException;
import com.sigl.projets.domain.InvalidRequestException;
import com.sigl.projets.domain.NotFoundException;
import com.sigl.projets.domain.Project;
import com.sigl.projets.domain.ProjectAction;
import com.sigl.projets.infrastructure.ProjectRepository;
import java.util.UUID;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

@Service
public class ProjectLifecycleService {

  /** The caller: user id and whether they are an administrator. */
  public record Caller(UUID userId, boolean admin) {}

  private final ProjectRepository projects;

  public ProjectLifecycleService(ProjectRepository projects) {
    this.projects = projects;
  }

  /**
   * The project manager moves the project; only an administrator reopens a closed one, and must
   * give a reason (API table: "CP (clôturer, archiver), ADMIN (rouvrir)").
   */
  @Transactional
  public Project apply(Caller caller, UUID projectId, ProjectAction action, String reason) {
    Project project =
        projects.findById(projectId).orElseThrow(() -> new NotFoundException("Project not found"));
    if (action == ProjectAction.REOPEN) {
      if (!caller.admin()) {
        throw new ForbiddenActionException("Only an administrator reopens a project");
      }
      if (reason == null || reason.isBlank()) {
        throw new InvalidRequestException("A reason is required to reopen a project");
      }
    } else if (action == ProjectAction.SUSPEND || action == ProjectAction.RESUME) {
      // PPO decision: the manager suspends or resumes, an administrator may replace them.
      if (!caller.admin() && !project.isManagedBy(caller.userId())) {
        throw new ForbiddenActionException("Only the project manager or an administrator does this");
      }
      if (action == ProjectAction.SUSPEND && (reason == null || reason.isBlank())) {
        throw new InvalidRequestException("A reason is required to suspend a project");
      }
    } else if (!project.isManagedBy(caller.userId())) {
      throw new ForbiddenActionException("Only the project manager changes the project state");
    }
    project.apply(action);
    return project;
  }
}
