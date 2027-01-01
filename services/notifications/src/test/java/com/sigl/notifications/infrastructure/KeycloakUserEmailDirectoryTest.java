package com.sigl.notifications.infrastructure;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;
import static org.springframework.test.web.client.match.MockRestRequestMatchers.requestTo;
import static org.springframework.test.web.client.response.MockRestResponseCreators.withResourceNotFound;
import static org.springframework.test.web.client.response.MockRestResponseCreators.withServerError;
import static org.springframework.test.web.client.response.MockRestResponseCreators.withSuccess;

import java.util.UUID;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.ValueSource;
import org.springframework.http.MediaType;
import org.springframework.test.web.client.MockRestServiceServer;
import org.springframework.test.web.client.ResponseCreator;
import org.springframework.web.client.HttpServerErrorException;
import org.springframework.web.client.RestClient;

class KeycloakUserEmailDirectoryTest {

  private static final String USERS_URI = "http://keycloak/admin/realms/sigl/users";

  private final UUID user = UUID.randomUUID();
  private MockRestServiceServer keycloak;
  private KeycloakUserEmailDirectory directory;

  @BeforeEach
  void setUp() {
    RestClient.Builder builder = RestClient.builder().baseUrl(USERS_URI);
    keycloak = MockRestServiceServer.bindTo(builder).build();
    directory = new KeycloakUserEmailDirectory(builder.build());
  }

  @Test
  void readsTheAddressOfAnActiveAccount() {
    answer(json("{\"username\":\"ada\",\"enabled\":true,\"email\":\"ada@example.invalid\"}"));

    assertThat(directory.emailOf(user)).contains("ada@example.invalid");
  }

  @ParameterizedTest
  @ValueSource(
      strings = {
        "{\"enabled\":false,\"email\":\"ada@example.invalid\"}",
        "{\"enabled\":true}",
        "{\"enabled\":true,\"email\":\" \"}"
      })
  void hasNoAddressForADisabledAccountOrAMissingEmail(String account) {
    answer(json(account));

    assertThat(directory.emailOf(user)).isEmpty();
  }

  @Test
  void hasNoAddressForADeletedAccount() {
    answer(withResourceNotFound());

    assertThat(directory.emailOf(user)).isEmpty();
  }

  @Test
  void failsWhenKeycloakDoesSoThatTheEventIsRetried() {
    answer(withServerError());

    assertThatThrownBy(() -> directory.emailOf(user)).isInstanceOf(HttpServerErrorException.class);
  }

  private void answer(ResponseCreator response) {
    keycloak.expect(requestTo(USERS_URI + "/" + user)).andRespond(response);
  }

  private static ResponseCreator json(String body) {
    return withSuccess(body, MediaType.APPLICATION_JSON);
  }
}
