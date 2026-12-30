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
import java.util.UUID;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.springframework.http.HttpMethod;
import org.springframework.http.HttpStatus;
import org.springframework.http.MediaType;
import org.springframework.test.web.client.MockRestServiceServer;
import org.springframework.web.client.ResourceAccessException;
import org.springframework.web.client.RestClient;

class KeycloakEmployeeDirectoryTest {

  private static final String USERS_URI = "http://keycloak/admin/realms/sigl/users";
  private static final UUID USER_ID = UUID.fromString("11111111-2222-3333-4444-555555555555");

  /** Hands out "token-1", then "token-2" once invalidated, like Keycloak after a new grant. */
  static final class FakeTokens implements ServiceTokenSource {
    int generation = 1;

    @Override
    public String token() {
      return "token-" + generation;
    }

    @Override
    public void invalidate(String refusedToken) {
      if (refusedToken.equals(token())) {
        generation++;
      }
    }
  }

  private final FakeTokens tokens = new FakeTokens();
  private MockRestServiceServer server;
  private KeycloakEmployeeDirectory directory;

  @BeforeEach
  void setUp() {
    RestClient.Builder builder = RestClient.builder();
    server = MockRestServiceServer.bindTo(builder).build();
    directory = new KeycloakEmployeeDirectory(builder, tokens, USERS_URI);
  }

  @Test
  void readsTheNamesWithTheServiceAccountToken() {
    server
        .expect(requestTo(USERS_URI + "/" + USER_ID))
        .andExpect(method(HttpMethod.GET))
        .andExpect(header("Authorization", "Bearer token-1"))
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
  void retriesOnceWithANewTokenAfterA401() {
    server
        .expect(requestTo(USERS_URI + "/" + USER_ID))
        .andExpect(header("Authorization", "Bearer token-1"))
        .andRespond(withStatus(HttpStatus.UNAUTHORIZED));
    server
        .expect(requestTo(USERS_URI + "/" + USER_ID))
        .andExpect(header("Authorization", "Bearer token-2"))
        .andRespond(withSuccess("{\"firstName\":\"Alice\",\"lastName\":\"Martin\"}", MediaType.APPLICATION_JSON));

    assertThat(directory.findByUserId(USER_ID)).contains(new EmployeeName(USER_ID, "Alice", "Martin"));
    server.verify();
  }

  @Test
  void aSecond401IsUnavailable() {
    server.expect(requestTo(USERS_URI + "/" + USER_ID)).andRespond(withStatus(HttpStatus.UNAUTHORIZED));
    server.expect(requestTo(USERS_URI + "/" + USER_ID)).andRespond(withStatus(HttpStatus.UNAUTHORIZED));

    assertThatThrownBy(() -> directory.findByUserId(USER_ID))
        .isInstanceOf(ServiceUnavailableException.class);
    server.verify();
    assertThat(tokens.generation).isEqualTo(2);
  }

  @Test
  void aFailedTokenGrantIsUnavailable() {
    ServiceTokenSource unreachable =
        new ServiceTokenSource() {
          @Override
          public String token() {
            throw new ResourceAccessException("Connection refused");
          }

          @Override
          public void invalidate(String refusedToken) {}
        };
    KeycloakEmployeeDirectory keycloakDown =
        new KeycloakEmployeeDirectory(RestClient.builder(), unreachable, USERS_URI);

    assertThatThrownBy(() -> keycloakDown.findByUserId(USER_ID))
        .isInstanceOf(ServiceUnavailableException.class);
  }
}
