package com.sigl.projets.application;

import com.sigl.projets.domain.DuplicateResourceException;
import com.sigl.projets.domain.Project;
import com.sigl.projets.domain.VisibilityLevel;
import com.sigl.projets.infrastructure.ProjectRepository;
import java.time.LocalDate;
import java.util.UUID;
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

  private final ProjectRepository projects;

  public ProjectService(ProjectRepository projects) {
    this.projects = projects;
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
}
