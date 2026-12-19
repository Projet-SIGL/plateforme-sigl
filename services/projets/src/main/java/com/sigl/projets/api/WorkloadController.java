package com.sigl.projets.api;

import com.sigl.projets.application.ProjectService.Viewer;
import com.sigl.projets.application.WorkloadService;
import com.sigl.projets.application.WorkloadService.Workload;
import java.time.LocalDate;
import java.util.UUID;
import org.springframework.format.annotation.DateTimeFormat;
import org.springframework.format.annotation.DateTimeFormat.ISO;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.security.core.Authentication;
import org.springframework.security.core.annotation.AuthenticationPrincipal;
import org.springframework.security.oauth2.jwt.Jwt;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;

/** Story L05: workload of the apprentices and teams, for HR, the management and admins. */
@RestController
@RequestMapping("/api/projets/charge")
class WorkloadController {

  private final WorkloadService service;

  WorkloadController(WorkloadService service) {
    this.service = service;
  }

  @GetMapping
  @PreAuthorize("hasAnyRole('HR', 'MANAGEMENT', 'ADMIN')")
  Workload workload(
      Authentication auth,
      @AuthenticationPrincipal Jwt jwt,
      @RequestParam(name = "debut") @DateTimeFormat(iso = ISO.DATE) LocalDate from,
      @RequestParam(name = "fin") @DateTimeFormat(iso = ISO.DATE) LocalDate to) {
    boolean management =
        auth.getAuthorities().stream().anyMatch(a -> a.getAuthority().equals("ROLE_MANAGEMENT"));
    return service.workload(new Viewer(UUID.fromString(jwt.getSubject()), management, false), from, to);
  }
}
