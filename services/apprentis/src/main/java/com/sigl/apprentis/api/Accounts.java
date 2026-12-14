package com.sigl.apprentis.api;

import java.util.UUID;
import org.springframework.security.oauth2.jwt.Jwt;

/** Reads the caller's Keycloak account id, the `sub` claim of the JWT. */
final class Accounts {

  private Accounts() {}

  /** Null when the subject is not a UUID: such a caller then matches no apprentice file. */
  static UUID idOf(Jwt jwt) {
    if (jwt == null || jwt.getSubject() == null) {
      return null;
    }
    try {
      return UUID.fromString(jwt.getSubject());
    } catch (IllegalArgumentException e) {
      return null;
    }
  }
}
