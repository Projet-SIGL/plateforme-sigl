package com.sigl.apprentis.infrastructure;

import com.sigl.apprentis.application.EmployeeDirectory;
import com.sigl.apprentis.domain.EmployeeName;
import com.sigl.apprentis.domain.ServiceUnavailableException;
import java.util.Arrays;
import java.util.Optional;
import java.util.Set;
import java.util.stream.Collectors;
import java.util.UUID;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.http.HttpHeaders;
import org.springframework.stereotype.Component;
import org.springframework.web.client.HttpClientErrorException;
import org.springframework.web.client.RestClient;
import org.springframework.web.client.RestClientException;

/**
 * Reads names from the Keycloak admin API ({@code GET /admin/realms/sigl/users/{id}}) with the
 * service account of this service, which only holds the {@code view-users} role.
 */
@Component
class KeycloakEmployeeDirectory implements EmployeeDirectory {

  private static final Logger LOG = LoggerFactory.getLogger(KeycloakEmployeeDirectory.class);

  /** Only the fields needed here: the admin API also returns e-mail, attributes, etc. */
  record KeycloakUser(String firstName, String lastName) {}

  record KeycloakRole(String name) {}

  private final RestClient client;
  private final ServiceTokenSource tokens;

  KeycloakEmployeeDirectory(
      RestClient.Builder builder,
      ServiceTokenSource tokens,
      @Value("${sigl.keycloak.admin-users-uri}") String adminUsersUri) {
    this.client = builder.baseUrl(adminUsersUri).build();
    this.tokens = tokens;
  }

  @Override
  public Optional<EmployeeName> findByUserId(UUID userId) {
    try {
      KeycloakUser user =
          client
              .get()
              .uri("/{id}", userId)
              .header(HttpHeaders.AUTHORIZATION, "Bearer " + tokens.token())
              .retrieve()
              .body(KeycloakUser.class);
      return Optional.ofNullable(user)
          .map(u -> new EmployeeName(userId, blankToNull(u.firstName()), blankToNull(u.lastName())));
    } catch (HttpClientErrorException.NotFound e) {
      return Optional.empty();
    } catch (RestClientException e) {
      // A 401 or 403 here means the service account lost view-users: worth a look in the logs.
      LOG.warn("User lookup in Keycloak failed: {}", e.getMessage());
      throw new ServiceUnavailableException("The user directory did not answer", e);
    }
  }

  @Override
  public Optional<Set<String>> realmRolesOf(UUID userId) {
    try {
      KeycloakRole[] roles =
          client
              .get()
              .uri("/{id}/role-mappings/realm/composite", userId)
              .header(HttpHeaders.AUTHORIZATION, "Bearer " + tokens.token())
              .retrieve()
              .body(KeycloakRole[].class);
      return Optional.of(
          roles == null
              ? Set.of()
              : Arrays.stream(roles).map(KeycloakRole::name).collect(Collectors.toUnmodifiableSet()));
    } catch (HttpClientErrorException.NotFound e) {
      return Optional.empty();
    } catch (RestClientException e) {
      LOG.warn("Role lookup in Keycloak failed: {}", e.getMessage());
      throw new ServiceUnavailableException("The user directory did not answer", e);
    }
  }

  private static String blankToNull(String value) {
    return value == null || value.isBlank() ? null : value;
  }
}
