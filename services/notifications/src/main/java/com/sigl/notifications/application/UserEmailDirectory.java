package com.sigl.notifications.application;

import java.util.Optional;
import java.util.UUID;

/** E-mail addresses are owned by Keycloak. */
public interface UserEmailDirectory {

  /** Empty when the account is unknown, disabled or has no address. */
  Optional<String> emailOf(UUID userId);
}
