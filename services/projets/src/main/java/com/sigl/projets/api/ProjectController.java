package com.sigl.projets.api;

import com.sigl.projets.application.ProjectService;
import com.sigl.projets.application.ProjectService.NewProject;
import com.sigl.projets.domain.Project;
import com.sigl.projets.domain.ProjectStatus;
import com.sigl.projets.domain.VisibilityLevel;
import jakarta.validation.Valid;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Size;
import java.time.LocalDate;
import java.util.UUID;
import org.springframework.http.HttpStatus;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.security.core.annotation.AuthenticationPrincipal;
import org.springframework.security.oauth2.jwt.Jwt;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.ResponseStatus;
import org.springframework.web.bind.annotation.RestController;

@RestController
@RequestMapping("/api/projets")
class ProjectController {

  record CreateProjectRequest(
      @NotBlank @Size(max = 200) String name,
      @NotBlank String description,
      @NotBlank @Size(max = 200) String client,
      @NotNull LocalDate startDate,
      @NotNull LocalDate endDate,
      @NotNull VisibilityLevel visibilityLevel) {}

  record ProjectResponse(
      UUID id,
      String name,
      String description,
      String client,
      LocalDate startDate,
      LocalDate endDate,
      VisibilityLevel visibilityLevel,
      ProjectStatus status,
      UUID projectManagerId) {
    static ProjectResponse of(Project p) {
      return new ProjectResponse(
          p.getId(),
          p.getName(),
          p.getDescription(),
          p.getClient(),
          p.getStartDate(),
          p.getEndDate(),
          p.getVisibilityLevel(),
          p.getStatus(),
          p.getManagerId());
    }
  }

  private final ProjectService service;

  ProjectController(ProjectService service) {
    this.service = service;
  }

  @PostMapping
  @ResponseStatus(HttpStatus.CREATED)
  @PreAuthorize("hasRole('PROJECT_MANAGER')")
  ProjectResponse create(
      @AuthenticationPrincipal Jwt jwt, @Valid @RequestBody CreateProjectRequest request) {
    NewProject project =
        new NewProject(
            request.name(),
            request.description(),
            request.client(),
            request.startDate(),
            request.endDate(),
            request.visibilityLevel());
    return ProjectResponse.of(service.create(UUID.fromString(jwt.getSubject()), project));
  }
}
