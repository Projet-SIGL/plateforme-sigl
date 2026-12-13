package com.sigl.projets.api;

import com.sigl.projets.application.ProjectService;
import com.sigl.projets.application.ProjectService.NewProject;
import com.sigl.projets.application.ProjectService.ProjectDetails;
import com.sigl.projets.application.ProjectService.ProjectFilter;
import com.sigl.projets.application.ProjectService.TeamView;
import com.sigl.projets.application.ProjectService.Viewer;
import com.sigl.projets.domain.Milestone;
import com.sigl.projets.domain.Project;
import com.sigl.projets.domain.ProjectStatus;
import com.sigl.projets.domain.VisibilityLevel;
import jakarta.validation.Valid;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Size;
import java.time.LocalDate;
import java.util.List;
import java.util.UUID;
import org.springframework.http.HttpStatus;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.security.core.Authentication;
import org.springframework.security.core.annotation.AuthenticationPrincipal;
import org.springframework.security.oauth2.jwt.Jwt;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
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

  record MilestoneView(UUID id, String label, LocalDate dueDate, LocalDate reachedAt) {
    static MilestoneView of(Milestone m) {
      return new MilestoneView(m.getId(), m.getLabel(), m.getDueDate(), m.getReachedAt());
    }
  }

  record ProjectDetailsResponse(
      ProjectResponse project, List<TeamView> teams, List<MilestoneView> milestones) {
    static ProjectDetailsResponse of(ProjectDetails details) {
      return new ProjectDetailsResponse(
          ProjectResponse.of(details.project()),
          details.teams(),
          details.milestones().stream().map(MilestoneView::of).toList());
    }
  }

  /** Every role but SCHOOL (rule R7, checked again behind the gateway). */
  private static final String PROJECT_READERS =
      "hasAnyRole('ADMIN', 'HR', 'MANAGEMENT', 'PROJECT_MANAGER', 'APPRENTICE', 'MASTER',"
          + " 'COLLABORATOR')";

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

  @GetMapping
  @PreAuthorize(PROJECT_READERS)
  List<ProjectResponse> search(
      Authentication auth,
      @AuthenticationPrincipal Jwt jwt,
      @RequestParam(name = "recherche", required = false) String text,
      @RequestParam(name = "etat", required = false) ProjectStatus status,
      @RequestParam(name = "visibilite", required = false) VisibilityLevel visibilityLevel) {
    return service.search(viewer(auth, jwt), new ProjectFilter(text, status, visibilityLevel))
        .stream()
        .map(ProjectResponse::of)
        .toList();
  }

  @GetMapping("/{projectId}")
  @PreAuthorize(PROJECT_READERS)
  ProjectDetailsResponse details(
      Authentication auth, @AuthenticationPrincipal Jwt jwt, @PathVariable UUID projectId) {
    return ProjectDetailsResponse.of(service.details(viewer(auth, jwt), projectId));
  }

  private static Viewer viewer(Authentication auth, Jwt jwt) {
    return new Viewer(
        UUID.fromString(jwt.getSubject()),
        hasRole(auth, "MANAGEMENT"),
        hasRole(auth, "MASTER"));
  }

  private static boolean hasRole(Authentication auth, String role) {
    return auth.getAuthorities().stream().anyMatch(a -> a.getAuthority().equals("ROLE_" + role));
  }
}
