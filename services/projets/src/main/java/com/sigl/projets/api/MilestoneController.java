package com.sigl.projets.api;

import com.sigl.projets.application.MilestoneService;
import com.sigl.projets.application.MilestoneService.PlannedMilestone;
import com.sigl.projets.domain.Milestone;
import com.sigl.projets.domain.ScheduleConflict;
import jakarta.validation.Valid;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Size;
import java.time.LocalDate;
import java.util.List;
import java.util.UUID;
import org.springframework.http.HttpStatus;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.security.core.annotation.AuthenticationPrincipal;
import org.springframework.security.oauth2.jwt.Jwt;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.ResponseStatus;
import org.springframework.web.bind.annotation.RestController;

@RestController
@RequestMapping("/api/projets/{projectId}/jalons")
class MilestoneController {

  record CreateMilestoneRequest(@NotBlank @Size(max = 200) String label, @NotNull LocalDate dueDate) {}

  record MilestoneResponse(
      UUID id,
      UUID projectId,
      String label,
      LocalDate dueDate,
      LocalDate reachedAt,
      List<ScheduleConflict> conflicts) {
    static MilestoneResponse of(PlannedMilestone planned) {
      Milestone m = planned.milestone();
      return new MilestoneResponse(
          m.getId(), m.getProjectId(), m.getLabel(), m.getDueDate(), m.getReachedAt(),
          planned.conflicts());
    }
  }

  private final MilestoneService service;

  MilestoneController(MilestoneService service) {
    this.service = service;
  }

  @PostMapping
  @ResponseStatus(HttpStatus.CREATED)
  @PreAuthorize("hasRole('PROJECT_MANAGER')")
  MilestoneResponse create(
      @AuthenticationPrincipal Jwt jwt,
      @PathVariable UUID projectId,
      @Valid @RequestBody CreateMilestoneRequest request) {
    return MilestoneResponse.of(
        service.create(
            UUID.fromString(jwt.getSubject()), projectId, request.label(), request.dueDate()));
  }
}
