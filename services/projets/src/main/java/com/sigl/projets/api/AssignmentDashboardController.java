package com.sigl.projets.api;

import com.sigl.projets.application.AssignmentDashboardService;
import com.sigl.projets.application.AssignmentDashboardService.ApprenticeLoad;
import com.sigl.projets.application.ProjectService.Viewer;
import java.time.LocalDate;
import java.util.List;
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

/** Story R07: assignments dashboard of HR, the management and admins. */
@RestController
@RequestMapping("/api/projets/affectations")
class AssignmentDashboardController {

  private final AssignmentDashboardService service;

  AssignmentDashboardController(AssignmentDashboardService service) {
    this.service = service;
  }

  @GetMapping("/tableau-de-bord")
  @PreAuthorize("hasAnyRole('HR', 'MANAGEMENT', 'ADMIN')")
  List<ApprenticeLoad> dashboard(
      Authentication auth,
      @AuthenticationPrincipal Jwt jwt,
      @RequestParam(name = "debut") @DateTimeFormat(iso = ISO.DATE) LocalDate from,
      @RequestParam(name = "fin") @DateTimeFormat(iso = ISO.DATE) LocalDate to) {
    boolean management =
        auth.getAuthorities().stream().anyMatch(a -> a.getAuthority().equals("ROLE_MANAGEMENT"));
    return service.dashboard(new Viewer(UUID.fromString(jwt.getSubject()), management, false), from, to);
  }
}
