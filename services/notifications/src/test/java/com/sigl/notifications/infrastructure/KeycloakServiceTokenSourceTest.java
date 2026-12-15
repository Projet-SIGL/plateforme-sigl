package com.sigl.notifications.infrastructure;

import static org.assertj.core.api.Assertions.assertThat;
import static org.springframework.test.web.client.ExpectedCount.once;
import static org.hamcrest.Matchers.containsString;
import static org.springframework.test.web.client.match.MockRestRequestMatchers.content;
import static org.springframework.test.web.client.match.MockRestRequestMatchers.method;
import static org.springframework.test.web.client.match.MockRestRequestMatchers.requestTo;
import static org.springframework.test.web.client.response.MockRestResponseCreators.withSuccess;

import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.springframework.http.HttpMethod;
import org.springframework.http.MediaType;
import org.springframework.test.web.client.MockRestServiceServer;
import org.springframework.web.client.RestClient;

class KeycloakServiceTokenSourceTest {

  private static final String TOKEN_URI = "http://keycloak/token";

  private MockRestServiceServer server;
  private KeycloakServiceTokenSource tokens;

  @BeforeEach
  void setUp() {
    RestClient.Builder builder = RestClient.builder();
    server = MockRestServiceServer.bindTo(builder).build();
    tokens = new KeycloakServiceTokenSource(builder, TOKEN_URI, "notifications", "secret");
  }

  @Test
  void requestsAClientCredentialsTokenOnceWhileItIsValid() {
    server
        .expect(once(), requestTo(TOKEN_URI))
        .andExpect(method(HttpMethod.POST))
        .andExpect(content().string(containsString("grant_type=client_credentials")))
        .andRespond(
            withSuccess("{\"access_token\":\"abc\",\"expires_in\":300}", MediaType.APPLICATION_JSON));

    assertThat(tokens.token()).isEqualTo("abc");
    assertThat(tokens.token()).isEqualTo("abc");
    server.verify();
  }
}
