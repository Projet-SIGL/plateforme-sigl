package com.sigl.projets.application;

import com.sigl.projets.domain.ForbiddenActionException;
import com.sigl.projets.domain.Project;
import com.sigl.projets.domain.VisibilityLevel;
import com.sigl.projets.infrastructure.ProjectRepository;
import java.util.Set;
import java.util.UUID;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

/** Story C02: the project manager sets who may see the project (rule R8). */
@Service
public class ProjectAccessService {

  private final ProjectRepository projects;

  public ProjectAccessService(ProjectRepository projects) {
    this.projects = projects;
  }

  @Transactional
  public Project changeVisibility(UUID requesterId, UUID projectId, VisibilityLevel level) {
    Project project = find(projectId);
    project.changeVisibility(requesterId, level);
    return projects.save(project);
  }

  @Transactional
  public Project authorizeByName(UUID requesterId, UUID projectId, Set<UUID> userIds) {
    Project project = find(projectId);
    project.authorizeByName(requesterId, userIds);
    return projects.save(project);
  }

  /** Same 403 as a project of someone else, so that project ids are not disclosed (L01). */
  private Project find(UUID projectId) {
    return projects
        .findById(projectId)
        .orElseThrow(() -> new ForbiddenActionException(ProjectService.NO_ACCESS));
  }
}
