package com.sigl.apprentis.api;

import com.sigl.apprentis.application.ApprenticeRegistrationService;
import com.sigl.apprentis.application.ApprenticeRegistrationService.Registration;
import com.sigl.apprentis.application.ApprenticeService;
import com.sigl.apprentis.application.ApprenticeService.Viewer;
import com.sigl.apprentis.domain.Apprentice;
import jakarta.validation.Valid;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Size;
import java.net.URI;
import java.time.LocalDate;
import java.util.List;
import java.util.UUID;
import org.springframework.http.ResponseEntity;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.security.core.Authentication;
import org.springframework.security.core.annotation.AuthenticationPrincipal;
import org.springframework.security.oauth2.jwt.Jwt;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.PutMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;

@RestController
@RequestMapping("/api/apprentis")
class ApprenticeController {

  record ApprenticeResponse(UUID id, String name, UUID schoolId, UUID masterId) {
    static ApprenticeResponse of(Apprentice a) {
      return new ApprenticeResponse(a.getId(), a.getName(), a.getSchoolId(), a.getMasterId());
    }
  }

  record MasterRequest(@NotNull UUID userId) {}

  /** Lengths of the data dictionary; the service checks the rest (dates, school, master). */
  record RegistrationRequest(
      @NotNull UUID userId,
      @NotBlank @Size(max = 100) String firstName,
      @NotBlank @Size(max = 100) String lastName,
      @NotBlank @Size(max = 200) String email,
      @NotNull LocalDate contractStartDate,
      @NotNull LocalDate contractEndDate,
      @NotBlank @Size(max = 150) String hostDepartment,
      @NotNull UUID schoolId,
      @NotNull UUID masterId) {}

  record ApprenticeFileResponse(
      UUID id,
      UUID userId,
      String name,
      String email,
      LocalDate contractStartDate,
      LocalDate contractEndDate,
      String hostDepartment,
      UUID schoolId,
      UUID masterId) {
    static ApprenticeFileResponse of(Apprentice a) {
      return new ApprenticeFileResponse(
          a.getId(),
          a.getUserId(),
          a.getName(),
          a.getEmail(),
          a.getContractStartDate(),
          a.getContractEndDate(),
          a.getHostDepartment(),
          a.getSchoolId(),
          a.getMasterId());
    }
  }

  private final ApprenticeService service;
  private final ApprenticeRegistrationService registration;

  ApprenticeController(ApprenticeService service, ApprenticeRegistrationService registration) {
    this.service = service;
    this.registration = registration;
  }

  /** Story R01: creates the file, linked to the apprentice's existing Keycloak account. */
  @PostMapping
  @PreAuthorize("hasRole('HR')")
  ResponseEntity<ApprenticeFileResponse> register(@Valid @RequestBody RegistrationRequest body) {
    Apprentice apprentice =
        registration.register(
            new Registration(
                body.userId(),
                body.firstName(),
                body.lastName(),
                body.email(),
                body.contractStartDate(),
                body.contractEndDate(),
                body.hostDepartment(),
                body.schoolId(),
                body.masterId()));
    return ResponseEntity.created(URI.create("/api/apprentis/" + apprentice.getId()))
        .body(ApprenticeFileResponse.of(apprentice));
  }

  @GetMapping
  @PreAuthorize("hasAnyRole('HR', 'ADMIN', 'MANAGEMENT', 'PROJECT_MANAGER', 'MASTER', 'SCHOOL')")
  List<ApprenticeResponse> search(
      Authentication auth, @AuthenticationPrincipal Jwt jwt, @RequestParam(required = false) String recherche) {
    boolean school = auth.getAuthorities().stream().anyMatch(a -> a.getAuthority().equals("ROLE_SCHOOL"));
    String claim = jwt.getClaimAsString("school_id");
    Viewer viewer = new Viewer(school, claim == null ? null : UUID.fromString(claim));
    return service.search(viewer, recherche).stream().map(ApprenticeResponse::of).toList();
  }

  /** Story R04: HR designates the apprenticeship master; it replaces the previous one. */
  @PutMapping("/{id}/maitre")
  @PreAuthorize("hasRole('HR')")
  ApprenticeResponse assignMaster(@PathVariable UUID id, @Valid @RequestBody MasterRequest body) {
    return ApprenticeResponse.of(service.assignMaster(id, body.userId()));
  }
}
