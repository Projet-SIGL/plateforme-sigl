package com.sigl.apprentis.api;

import com.sigl.apprentis.application.ApprenticeFileService;
import com.sigl.apprentis.application.ApprenticeFileService.FileReader;
import com.sigl.apprentis.domain.Apprentice;
import java.util.List;
import java.util.UUID;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.security.core.Authentication;
import org.springframework.security.core.annotation.AuthenticationPrincipal;
import org.springframework.security.oauth2.jwt.Jwt;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

@RestController
@RequestMapping("/api/apprentis")
class ApprenticeFileController {

  record FileResponse(
      UUID id,
      String name,
      UUID schoolId,
      UUID masterId,
      boolean archived,
      List<String> skills,
      List<String> technologies) {
    static FileResponse of(Apprentice a) {
      return new FileResponse(
          a.getId(), a.getName(), a.getSchoolId(), a.getMasterId(), a.isArchived(), a.getSkills(), a.getTechnologies());
    }
  }

  private final ApprenticeFileService service;

  ApprenticeFileController(ApprenticeFileService service) {
    this.service = service;
  }

  @GetMapping("/{apprenticeId:[0-9a-fA-F-]{36}}")
  @PreAuthorize("hasAnyRole('HR', 'MASTER', 'APPRENTICE')")
  FileResponse read(Authentication auth, @AuthenticationPrincipal Jwt jwt, @PathVariable UUID apprenticeId) {
    boolean hr = auth.getAuthorities().stream().anyMatch(a -> a.getAuthority().equals("ROLE_HR"));
    return FileResponse.of(service.read(new FileReader(Accounts.idOf(jwt), hr), apprenticeId));
  }
}
