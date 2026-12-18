package com.sigl.apprentis.api;

import com.sigl.apprentis.application.ApprenticeProfileService;
import com.sigl.apprentis.domain.Apprentice;
import java.util.List;
import java.util.UUID;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.security.core.annotation.AuthenticationPrincipal;
import org.springframework.security.oauth2.jwt.Jwt;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PatchMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

@RestController
@RequestMapping("/api/apprentis/{apprenticeId}/profil")
class ApprenticeProfileController {

  record ProfileRequest(List<String> skills, List<String> technologies) {}

  record ProfileResponse(UUID apprenticeId, List<String> skills, List<String> technologies) {
    static ProfileResponse of(Apprentice a) {
      return new ProfileResponse(a.getId(), a.getSkills(), a.getTechnologies());
    }
  }

  private final ApprenticeProfileService service;

  ApprenticeProfileController(ApprenticeProfileService service) {
    this.service = service;
  }

  @GetMapping
  @PreAuthorize("hasRole('APPRENTICE')")
  ProfileResponse read(@PathVariable UUID apprenticeId, @AuthenticationPrincipal Jwt jwt) {
    return ProfileResponse.of(service.read(apprenticeId, Accounts.idOf(jwt)));
  }

  @PatchMapping
  @PreAuthorize("hasRole('APPRENTICE')")
  ProfileResponse complete(
      @PathVariable UUID apprenticeId,
      @AuthenticationPrincipal Jwt jwt,
      @RequestBody ProfileRequest request) {
    return ProfileResponse.of(
        service.complete(apprenticeId, Accounts.idOf(jwt), request.skills(), request.technologies()));
  }
}
