package com.sigl.projets.api;

import com.sigl.projets.application.PortfolioService;
import com.sigl.projets.application.PortfolioService.Portfolio;
import com.sigl.projets.application.ProjectService.Viewer;
import java.time.LocalDate;
import java.time.ZoneId;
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

/** Story L04: portfolio dashboard of HR, the management and admins. */
@RestController
@RequestMapping("/api/projets/portefeuille")
class PortfolioController {

  /** Due dates are company days: a milestone is late from the day after its due date in France. */
  static final ZoneId COMPANY_ZONE = ZoneId.of("Europe/Paris");

  private final PortfolioService service;

  PortfolioController(PortfolioService service) {
    this.service = service;
  }

  @GetMapping
  @PreAuthorize("hasAnyRole('HR', 'MANAGEMENT', 'ADMIN')")
  Portfolio portfolio(
      Authentication auth,
      @AuthenticationPrincipal Jwt jwt,
      @RequestParam(name = "debut", required = false) @DateTimeFormat(iso = ISO.DATE) LocalDate from,
      @RequestParam(name = "fin", required = false) @DateTimeFormat(iso = ISO.DATE) LocalDate to) {
    boolean management =
        auth.getAuthorities().stream().anyMatch(a -> a.getAuthority().equals("ROLE_MANAGEMENT"));
    Viewer viewer = new Viewer(UUID.fromString(jwt.getSubject()), management, false);
    return service.portfolio(viewer, LocalDate.now(COMPANY_ZONE), from, to);
  }
}
