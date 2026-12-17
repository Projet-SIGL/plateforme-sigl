package com.sigl.apprentis.infrastructure;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;
import static org.springframework.test.web.client.match.MockRestRequestMatchers.header;
import static org.springframework.test.web.client.match.MockRestRequestMatchers.method;
import static org.springframework.test.web.client.match.MockRestRequestMatchers.requestTo;
import static org.springframework.test.web.client.response.MockRestResponseCreators.withResourceNotFound;
import static org.springframework.test.web.client.response.MockRestResponseCreators.withStatus;
import static org.springframework.test.web.client.response.MockRestResponseCreators.withSuccess;

import com.sigl.apprentis.domain.EmployeeName;
import com.sigl.apprentis.domain.ServiceUnavailableException;
import java.util.Set;
import java.util.UUID;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.springframework.http.HttpMethod;
import org.springframework.http.HttpStatus;
import org.springframework.http.MediaType;
import org.springframework.test.web.client.MockRestServiceServer;
import org.springframework.web.client.RestClient;

class KeycloakEmployeeDirectoryTest {

  private static final String USERS_URI = "http://keycloak/admin/realms/sigl/users";
  private static final UUID USER_ID = UUID.fromString("11111111-2222-3333-4444-555555555555");

  private MockRestServiceServer server;
  private KeycloakEmployeeDirectory directory;

  @BeforeEach
  void setUp() {
    RestClient.Builder builder = RestClient.builder();
    server = MockRestServiceServer.bindTo(builder).build();
    directory = new KeycloakEmployeeDirectory(builder, () -> "service-token", USERS_URI);
  }

  @Test
  void readsTheNamesWithTheServiceAccountToken() {
    server
        .expect(requestTo(USERS_URI + "/" + USER_ID))
        .andExpect(method(HttpMethod.GET))
        .andExpect(header("Authorization", "Bearer service-token"))
        .andRespond(
            withSuccess(
                "{\"id\":\"" + USER_ID + "\",\"username\":\"amartin\",\"email\":\"a@example.com\","
                    + "\"firstName\":\"Alice\",\"lastName\":\"Martin\"}",
                MediaType.APPLICATION_JSON));

    assertThat(directory.findByUserId(USER_ID)).contains(new EmployeeName(USER_ID, "Alice", "Martin"));
    server.verify();
  }

  @Test
  void turnsMissingOrBlankNamesIntoNull() {
    server
        .expect(requestTo(USERS_URI + "/" + USER_ID))
        .andRespond(withSuccess("{\"firstName\":\" \"}", MediaType.APPLICATION_JSON));

    assertThat(directory.findByUserId(USER_ID)).contains(new EmployeeName(USER_ID, null, null));
  }

  @Test
  void anUnknownAccountIsEmpty() {
    server.expect(requestTo(USERS_URI + "/" + USER_ID)).andRespond(withResourceNotFound());

    assertThat(directory.findByUserId(USER_ID)).isEmpty();
  }

  @Test
  void aKeycloakFailureIsUnavailable() {
    server
        .expect(requestTo(USERS_URI + "/" + USER_ID))
        .andRespond(withStatus(HttpStatus.FORBIDDEN));

    assertThatThrownBy(() -> directory.findByUserId(USER_ID))
        .isInstanceOf(ServiceUnavailableException.class);
  }

  @Test
  void readsTheEffectiveRealmRoles() {
    server
        .expect(requestTo(USERS_URI + "/" + USER_ID + "/role-mappings/realm/composite"))
        .andExpect(method(HttpMethod.GET))
        .andExpect(header("Authorization", "Bearer service-token"))
        .andRespond(
            withSuccess(
                "[{\"id\":\"r1\",\"name\":\"MASTER\",\"composite\":false},"
                    + "{\"id\":\"r2\",\"name\":\"default-roles-sigl\",\"composite\":true}]",
                MediaType.APPLICATION_JSON));

    assertThat(directory.realmRolesOf(USER_ID)).contains(Set.of("MASTER", "default-roles-sigl"));
    server.verify();
  }

  @Test
  void hasNoRolesForAnUnknownAccount() {
    server
        .expect(requestTo(USERS_URI + "/" + USER_ID + "/role-mappings/realm/composite"))
        .andRespond(withResourceNotFound());

    assertThat(directory.realmRolesOf(USER_ID)).isEmpty();
  }

  @Test
  void reportsAnUnreachableDirectoryWhenReadingRoles() {
    server
        .expect(requestTo(USERS_URI + "/" + USER_ID + "/role-mappings/realm/composite"))
        .andRespond(withStatus(HttpStatus.FORBIDDEN));

    assertThatThrownBy(() -> directory.realmRolesOf(USER_ID))
        .isInstanceOf(ServiceUnavailableException.class);
  }
}
