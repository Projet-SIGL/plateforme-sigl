package com.sigl.apprentis.api;

import com.sigl.apprentis.application.CalendarService;
import com.sigl.apprentis.application.CalendarService.Reader;
import com.sigl.apprentis.domain.CalendarPeriod;
import com.sigl.apprentis.domain.PeriodType;
import java.time.LocalDate;
import java.util.List;
import java.util.Set;
import java.util.UUID;
import org.springframework.format.annotation.DateTimeFormat;
import org.springframework.format.annotation.DateTimeFormat.ISO;
import org.springframework.http.HttpHeaders;
import org.springframework.http.HttpStatus;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.security.core.Authentication;
import org.springframework.security.core.annotation.AuthenticationPrincipal;
import org.springframework.security.oauth2.jwt.Jwt;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestHeader;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.ResponseStatus;
import org.springframework.web.bind.annotation.RestController;

@RestController
@RequestMapping("/api/apprentis/{apprenticeId}/calendrier")
class CalendarController {

  record PeriodRequest(PeriodType type, LocalDate start, LocalDate end) {}

  record PeriodResponse(UUID id, PeriodType type, LocalDate start, LocalDate end) {
    static PeriodResponse of(CalendarPeriod p) {
      return new PeriodResponse(p.getId(), p.getType(), p.getStartDate(), p.getEndDate());
    }
  }

  private final CalendarService service;

  CalendarController(CalendarService service) {
    this.service = service;
  }

  /** Roles that read any apprentice's calendar; an APPRENTICE reads only their own. */
  private static final Set<String> READS_ANY_CALENDAR =
      Set.of("ROLE_HR", "ROLE_ADMIN", "ROLE_MANAGEMENT", "ROLE_PROJECT_MANAGER", "ROLE_MASTER");

  @GetMapping
  @PreAuthorize("hasAnyRole('HR', 'ADMIN', 'MANAGEMENT', 'PROJECT_MANAGER', 'MASTER', 'APPRENTICE')")
  List<PeriodResponse> list(
      Authentication auth,
      @AuthenticationPrincipal Jwt jwt,
      @PathVariable UUID apprenticeId,
      @RequestParam(name = "debut", required = false) @DateTimeFormat(iso = ISO.DATE) LocalDate from,
      @RequestParam(name = "fin", required = false) @DateTimeFormat(iso = ISO.DATE) LocalDate to) {
    boolean readsAny =
        auth.getAuthorities().stream().anyMatch(a -> READS_ANY_CALENDAR.contains(a.getAuthority()));
    Reader reader = new Reader(Accounts.idOf(jwt), readsAny);
    return service.read(reader, apprenticeId, from, to).stream().map(PeriodResponse::of).toList();
  }

  @PostMapping("/periodes")
  @ResponseStatus(HttpStatus.CREATED)
  @PreAuthorize("hasAnyRole('HR', 'ADMIN')")
  PeriodResponse add(@PathVariable UUID apprenticeId, @RequestBody PeriodRequest body) {
    return PeriodResponse.of(
        service.addPresencePeriod(apprenticeId, body.type(), body.start(), body.end()));
  }

  @PostMapping(value = "/import", consumes = {"text/csv", "text/plain", "text/calendar"})
  @ResponseStatus(HttpStatus.CREATED)
  @PreAuthorize("hasAnyRole('HR', 'ADMIN')")
  List<PeriodResponse> importFile(
      @PathVariable UUID apprenticeId,
      @RequestHeader(HttpHeaders.CONTENT_TYPE) String contentType,
      @RequestBody String content) {
    List<CalendarPeriod> imported =
        contentType.startsWith("text/calendar")
            ? service.importIcal(apprenticeId, content)
            : service.importCsv(apprenticeId, content);
    return imported.stream().map(PeriodResponse::of).toList();
  }
}
