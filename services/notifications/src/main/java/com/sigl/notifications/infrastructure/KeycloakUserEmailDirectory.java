package com.sigl.notifications.infrastructure;

import com.sigl.notifications.application.UserEmailDirectory;
import java.util.Optional;
import java.util.UUID;
import org.springframework.beans.factory.annotation.Qualifier;
import org.springframework.stereotype.Component;
import org.springframework.web.client.HttpClientErrorException;
import org.springframework.web.client.RestClient;

/**
 * Reads the address from the Keycloak admin API ({@code GET /admin/realms/sigl/users/{id}}) with the
 * service account, which holds {@code view-users} for this (see {@link InternalClientConfig}).
 */
@Component
class KeycloakUserEmailDirectory implements UserEmailDirectory {

  /** Only the fields needed here: the admin API also returns names, attributes, etc. */
  record KeycloakUser(String email, boolean enabled) {}

  private final RestClient keycloakUsers;

  KeycloakUserEmailDirectory(@Qualifier("keycloakUsersClient") RestClient keycloakUsers) {
    this.keycloakUsers = keycloakUsers;
  }

  @Override
  public Optional<String> emailOf(UUID userId) {
    try {
      KeycloakUser user =
          keycloakUsers.get().uri("/{id}", userId).retrieve().body(KeycloakUser.class);
      return Optional.ofNullable(user)
          .filter(KeycloakUser::enabled)
          .map(KeycloakUser::email)
          .filter(email -> !email.isBlank());
    } catch (HttpClientErrorException.NotFound e) {
      return Optional.empty();
    }
  }
}
