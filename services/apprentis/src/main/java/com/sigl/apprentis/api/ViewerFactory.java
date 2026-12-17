package com.sigl.apprentis.api;

import com.sigl.apprentis.application.ApprenticeService.Viewer;
import java.util.UUID;
import org.springframework.security.core.Authentication;
import org.springframework.security.oauth2.jwt.Jwt;

final class ViewerFactory {

  private ViewerFactory() {}

  static Viewer of(Authentication auth, Jwt jwt) {
    boolean school =
        auth.getAuthorities().stream().anyMatch(a -> a.getAuthority().equals("ROLE_SCHOOL"));
    String claim = jwt.getClaimAsString("school_id");
    return new Viewer(school, claim == null ? null : UUID.fromString(claim));
  }
}
