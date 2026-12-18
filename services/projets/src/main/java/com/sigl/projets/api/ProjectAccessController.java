package com.sigl.projets.api;

import com.sigl.projets.application.ProjectAccessService;
import com.sigl.projets.domain.Project;
import com.sigl.projets.domain.VisibilityLevel;
import jakarta.validation.Valid;
import jakarta.validation.constraints.NotNull;
import java.util.Set;
import java.util.UUID;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.security.core.annotation.AuthenticationPrincipal;
import org.springframework.security.oauth2.jwt.Jwt;
import org.springframework.web.bind.annotation.PatchMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PutMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

/** Story C02: visibility level and named access, set by the manager of the project only. */
@RestController
@RequestMapping("/api/projets/{projectId}")
class ProjectAccessController {

  record VisibilityRequest(@NotNull VisibilityLevel visibilityLevel) {}

  record VisibilityResponse(UUID projectId, VisibilityLevel visibilityLevel) {
    static VisibilityResponse of(Project p) {
      return new VisibilityResponse(p.getId(), p.getVisibilityLevel());
    }
  }

  record NamedAccessRequest(@NotNull Set<UUID> userIds) {}

  record NamedAccessResponse(UUID projectId, VisibilityLevel visibilityLevel, Set<UUID> userIds) {
    static NamedAccessResponse of(Project p) {
      return new NamedAccessResponse(p.getId(), p.getVisibilityLevel(), p.getAuthorizedUserIds());
    }
  }

  private final ProjectAccessService service;

  ProjectAccessController(ProjectAccessService service) {
    this.service = service;
  }

  @PatchMapping
  @PreAuthorize("hasRole('PROJECT_MANAGER')")
  VisibilityResponse changeVisibility(
      @AuthenticationPrincipal Jwt jwt,
      @PathVariable UUID projectId,
      @Valid @RequestBody VisibilityRequest request) {
    return VisibilityResponse.of(
        service.changeVisibility(UUID.fromString(jwt.getSubject()), projectId, request.visibilityLevel()));
  }

  @PutMapping("/acces-confidentiel")
  @PreAuthorize("hasRole('PROJECT_MANAGER')")
  NamedAccessResponse authorizeByName(
      @AuthenticationPrincipal Jwt jwt,
      @PathVariable UUID projectId,
      @Valid @RequestBody NamedAccessRequest request) {
    return NamedAccessResponse.of(
        service.authorizeByName(UUID.fromString(jwt.getSubject()), projectId, request.userIds()));
  }
}
