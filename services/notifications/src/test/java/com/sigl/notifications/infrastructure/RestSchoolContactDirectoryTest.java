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
import org.springframework.http.MediaType;
import org.springframework.test.web.client.MockRestServiceServer;
import org.springframework.web.client.RestClient;

class RestSchoolContactDirectoryTest {

  private final UUID school = UUID.randomUUID();
  private MockRestServiceServer server;
  private RestSchoolContactDirectory directory;

  @BeforeEach
  void setUp() {
    RestClient.Builder builder = RestClient.builder();
    server = MockRestServiceServer.bindTo(builder).build();
    directory = new RestSchoolContactDirectory(builder, () -> "service-token", "http://apprentices");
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
}
