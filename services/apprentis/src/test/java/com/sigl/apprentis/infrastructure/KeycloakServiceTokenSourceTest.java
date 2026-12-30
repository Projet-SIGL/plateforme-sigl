package com.sigl.apprentis.infrastructure;

import static org.assertj.core.api.Assertions.assertThat;
import static org.hamcrest.Matchers.containsString;
import static org.springframework.test.web.client.ExpectedCount.once;
import static org.springframework.test.web.client.ExpectedCount.twice;
import static org.springframework.test.web.client.match.MockRestRequestMatchers.content;
import static org.springframework.test.web.client.match.MockRestRequestMatchers.method;
import static org.springframework.test.web.client.match.MockRestRequestMatchers.requestTo;
import static org.springframework.test.web.client.response.MockRestResponseCreators.withSuccess;

import org.junit.jupiter.api.Test;
import org.springframework.http.HttpMethod;
import org.springframework.http.MediaType;
import org.springframework.test.web.client.MockRestServiceServer;
import org.springframework.web.client.RestClient;

class KeycloakServiceTokenSourceTest {

  private static final String TOKEN_URI = "http://keycloak/token";

  @Test
  void requestsAClientCredentialsTokenOnceWhileItIsValid() {
    RestClient.Builder builder = RestClient.builder();
    MockRestServiceServer server = MockRestServiceServer.bindTo(builder).build();
    KeycloakServiceTokenSource tokens =
        new KeycloakServiceTokenSource(builder, TOKEN_URI, "sigl-apprentis", "secret");
    server
        .expect(once(), requestTo(TOKEN_URI))
        .andExpect(method(HttpMethod.POST))
        .andExpect(content().string(containsString("grant_type=client_credentials")))
        .andExpect(content().string(containsString("client_id=sigl-apprentis")))
        .andRespond(
            withSuccess("{\"access_token\":\"abc\",\"expires_in\":300}", MediaType.APPLICATION_JSON));

    assertThat(tokens.token()).isEqualTo("abc");
    assertThat(tokens.token()).isEqualTo("abc");
    server.verify();
  }

  @Test
  void requestsANewTokenOnceTheCachedOneIsInvalidated() {
    RestClient.Builder builder = RestClient.builder();
    MockRestServiceServer server = MockRestServiceServer.bindTo(builder).build();
    KeycloakServiceTokenSource tokens =
        new KeycloakServiceTokenSource(builder, TOKEN_URI, "sigl-apprentis", "secret");
    server
        .expect(twice(), requestTo(TOKEN_URI))
        .andRespond(
            withSuccess("{\"access_token\":\"abc\",\"expires_in\":300}", MediaType.APPLICATION_JSON));

    tokens.token();
    tokens.invalidate("abc");
    tokens.token();
    server.verify();
  }

  @Test
  void keepsANewerTokenWhenAnOlderOneIsReportedAsRefused() {
    RestClient.Builder builder = RestClient.builder();
    MockRestServiceServer server = MockRestServiceServer.bindTo(builder).build();
    KeycloakServiceTokenSource tokens =
        new KeycloakServiceTokenSource(builder, TOKEN_URI, "sigl-apprentis", "secret");
    server
        .expect(twice(), requestTo(TOKEN_URI))
        .andRespond(
            withSuccess("{\"access_token\":\"abc\",\"expires_in\":300}", MediaType.APPLICATION_JSON));

    tokens.token();
    tokens.invalidate("abc");
    tokens.token();
    // Other lookups that failed with the old token report it late: no third grant.
    tokens.invalidate("old-token");
    tokens.token();
    server.verify();
  }
}
