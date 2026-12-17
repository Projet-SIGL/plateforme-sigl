package com.sigl.projets.api;

import com.sigl.projets.application.TeamService;
import com.sigl.projets.application.TeamService.Actor;
import com.sigl.projets.domain.Team;
import jakarta.validation.Valid;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Size;
import java.util.Set;
import java.util.UUID;
import org.springframework.http.HttpStatus;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.security.core.annotation.AuthenticationPrincipal;
import org.springframework.security.oauth2.jwt.Jwt;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.PutMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.ResponseStatus;
import org.springframework.web.bind.annotation.RestController;

@RestController
@RequestMapping("/api/projets/{projectId}/equipes")
class TeamController {

  record CreateTeamRequest(@NotBlank @Size(max = 100) String name) {}

  record MembersRequest(@NotNull Set<UUID> members) {}

  record TeamResponse(UUID id, UUID projectId, String name, Set<UUID> members) {
    static TeamResponse of(Team t) {
      return new TeamResponse(t.getId(), t.getProjectId(), t.getName(), t.getMemberIds());
    }
  }

  private final TeamService service;

  TeamController(TeamService service) {
    this.service = service;
  }

  private static Actor actor(Jwt jwt) {
    return new Actor(UUID.fromString(jwt.getSubject()));
  }

  @PostMapping
  @ResponseStatus(HttpStatus.CREATED)
  @PreAuthorize("hasRole('PROJECT_MANAGER')")
  TeamResponse create(
      @AuthenticationPrincipal Jwt jwt,
      @PathVariable UUID projectId,
      @Valid @RequestBody CreateTeamRequest request) {
    return TeamResponse.of(service.create(actor(jwt), projectId, request.name()));
  }

  @PutMapping("/{teamId}/membres")
  @PreAuthorize("hasRole('PROJECT_MANAGER')")
  TeamResponse replaceMembers(
      @AuthenticationPrincipal Jwt jwt,
      @PathVariable UUID projectId,
      @PathVariable UUID teamId,
      @Valid @RequestBody MembersRequest request) {
    return TeamResponse.of(
        service.replaceMembers(actor(jwt), projectId, teamId, request.members()));
  }
}
