package com.sigl.projets.api;

import com.sigl.projets.application.TeamGanttService;
import com.sigl.projets.application.TeamGanttService.Gantt;
import java.time.LocalDate;
import java.util.UUID;
import org.springframework.format.annotation.DateTimeFormat;
import org.springframework.format.annotation.DateTimeFormat.ISO;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.security.core.annotation.AuthenticationPrincipal;
import org.springframework.security.oauth2.jwt.Jwt;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;

/** Story C15: Gantt chart of the team's workload, for the project manager. */
@RestController
@RequestMapping("/api/projets/{projectId}/charge")
class TeamGanttController {

  private final TeamGanttService service;

  TeamGanttController(TeamGanttService service) {
    this.service = service;
  }

  @GetMapping
  @PreAuthorize("hasRole('PROJECT_MANAGER')")
  Gantt gantt(
      @AuthenticationPrincipal Jwt jwt,
      @PathVariable UUID projectId,
      @RequestParam(name = "debut", required = false) @DateTimeFormat(iso = ISO.DATE) LocalDate from,
      @RequestParam(name = "fin", required = false) @DateTimeFormat(iso = ISO.DATE) LocalDate to) {
    return service.gantt(UUID.fromString(jwt.getSubject()), projectId, from, to);
  }
}
