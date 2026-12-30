package com.sigl.notifications.infrastructure;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;
import static org.springframework.test.web.client.match.MockRestRequestMatchers.header;
import static org.springframework.test.web.client.match.MockRestRequestMatchers.requestTo;
import static org.springframework.test.web.client.response.MockRestResponseCreators.withResourceNotFound;
import static org.springframework.test.web.client.response.MockRestResponseCreators.withSuccess;

import com.sigl.notifications.domain.NotFoundException;
import java.util.UUID;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import java.time.Instant;
import org.springframework.http.MediaType;
import org.springframework.security.oauth2.client.OAuth2AuthorizedClient;
import org.springframework.security.oauth2.client.OAuth2AuthorizedClientManager;
import org.springframework.security.oauth2.client.registration.ClientRegistration;
import org.springframework.security.oauth2.core.AuthorizationGrantType;
import org.springframework.security.oauth2.core.OAuth2AccessToken;
import org.springframework.test.web.client.MockRestServiceServer;
import org.springframework.web.client.RestClient;

class RestSchoolContactDirectoryTest {

  private final UUID school = UUID.randomUUID();
  private MockRestServiceServer server;
  private RestSchoolContactDirectory directory;

  @BeforeEach
  void setUp() {
    RestClient.Builder builder =
        RestClient.builder()
            .baseUrl("http://apprentices")
            .requestInterceptor(InternalClientConfig.serviceAccountInterceptor(serviceAccountWithToken()));
    server = MockRestServiceServer.bindTo(builder).build();
    directory = new RestSchoolContactDirectory(builder.build());
  }

  @Test
  void readsTheContactUserIdsWithTheServiceAccountToken() {
    UUID tutor = UUID.randomUUID();
    UUID registrar = UUID.randomUUID();
    server
        .expect(requestTo("http://apprentices/internal/ecoles/" + school + "/contacts"))
        .andExpect(header("Authorization", "Bearer service-token"))
        .andRespond(
            withSuccess(
                """
                [{"contactId":"%s","userId":"%s","position":"ACADEMIC_TUTOR"},
                 {"contactId":"%s","userId":"%s","position":"REGISTRAR"}]
                """
                    .formatted(UUID.randomUUID(), tutor, UUID.randomUUID(), registrar),
                MediaType.APPLICATION_JSON));

    assertThat(directory.contactUserIdsOf(school)).containsExactly(tutor, registrar);
    server.verify();
  }

  @Test
  void mapsAnUnknownSchoolToNotFound() {
    server
        .expect(requestTo("http://apprentices/internal/ecoles/" + school + "/contacts"))
        .andRespond(withResourceNotFound());

    assertThatThrownBy(() -> directory.contactUserIdsOf(school)).isInstanceOf(NotFoundException.class);
  }

  /** Stands for Keycloak: the client manager hands out a fixed service-account token. */
  private static OAuth2AuthorizedClientManager serviceAccountWithToken() {
    ClientRegistration registration =
        ClientRegistration.withRegistrationId(InternalClientConfig.REGISTRATION_ID)
            .clientId("notifications")
            .authorizationGrantType(AuthorizationGrantType.CLIENT_CREDENTIALS)
            .tokenUri("http://keycloak/token")
            .build();
    OAuth2AccessToken token =
        new OAuth2AccessToken(
            OAuth2AccessToken.TokenType.BEARER, "service-token", Instant.now(), Instant.now().plusSeconds(300));
    return request -> new OAuth2AuthorizedClient(registration, "notifications", token);
  }
}
