package com.sigl.projets.api;

import com.sigl.projets.application.PortfolioExport;
import com.sigl.projets.application.PortfolioService;
import com.sigl.projets.application.PortfolioService.Portfolio;
import com.sigl.projets.application.ProjectService.Viewer;
import com.sigl.projets.domain.InvalidRequestException;
import java.nio.charset.StandardCharsets;
import java.time.LocalDate;
import java.time.ZoneId;
import java.util.UUID;
import org.springframework.format.annotation.DateTimeFormat;
import org.springframework.http.ContentDisposition;
import org.springframework.http.HttpHeaders;
import org.springframework.http.MediaType;
import org.springframework.http.ResponseEntity;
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

  private static final MediaType CSV = new MediaType("text", "csv", StandardCharsets.UTF_8);

  private final PortfolioService service;
  private final PortfolioExport export;

  PortfolioController(PortfolioService service, PortfolioExport export) {
    this.service = service;
    this.export = export;
  }

  @GetMapping
  @PreAuthorize("hasAnyRole('HR', 'MANAGEMENT', 'ADMIN')")
  Portfolio portfolio(
      Authentication auth,
      @AuthenticationPrincipal Jwt jwt,
      @RequestParam(name = "debut", required = false) @DateTimeFormat(iso = ISO.DATE) LocalDate from,
      @RequestParam(name = "fin", required = false) @DateTimeFormat(iso = ISO.DATE) LocalDate to) {
    return service.portfolio(viewer(auth, jwt), LocalDate.now(COMPANY_ZONE), from, to);
  }

  /** Story L06: the same indicators as a file, {@code format=csv} or {@code format=pdf}. */
  @GetMapping("/export")
  @PreAuthorize("hasAnyRole('HR', 'MANAGEMENT', 'ADMIN')")
  ResponseEntity<byte[]> export(
      Authentication auth,
      @AuthenticationPrincipal Jwt jwt,
      @RequestParam String format,
      @RequestParam(name = "debut", required = false) @DateTimeFormat(iso = ISO.DATE) LocalDate from,
      @RequestParam(name = "fin", required = false) @DateTimeFormat(iso = ISO.DATE) LocalDate to) {
    if (!format.equals("csv") && !format.equals("pdf")) {
      throw new InvalidRequestException("format must be csv or pdf");
    }
    LocalDate today = LocalDate.now(COMPANY_ZONE);
    Portfolio portfolio = service.portfolio(viewer(auth, jwt), today, from, to);
    boolean csv = format.equals("csv");
    byte[] body = csv ? export.csv(portfolio) : export.pdf(portfolio, today);
    String fileName = "indicateurs-portefeuille-" + today + "." + format;
    return ResponseEntity.ok()
        .contentType(csv ? CSV : MediaType.APPLICATION_PDF)
        .header(HttpHeaders.CONTENT_DISPOSITION, ContentDisposition.attachment().filename(fileName).build().toString())
        .body(body);
  }

  private static Viewer viewer(Authentication auth, Jwt jwt) {
    boolean management =
        auth.getAuthorities().stream().anyMatch(a -> a.getAuthority().equals("ROLE_MANAGEMENT"));
    return new Viewer(UUID.fromString(jwt.getSubject()), management, false);
  }
}
