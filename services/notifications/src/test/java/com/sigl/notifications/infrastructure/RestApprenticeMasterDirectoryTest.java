package com.sigl.notifications.infrastructure;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;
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

class RestApprenticeMasterDirectoryTest {

  private final UUID apprentice = UUID.randomUUID();
  private MockRestServiceServer server;
  private RestApprenticeMasterDirectory directory;

  @BeforeEach
  void setUp() {
    RestClient.Builder builder = RestClient.builder().baseUrl("http://apprentices");
    server = MockRestServiceServer.bindTo(builder).build();
    directory = new RestApprenticeMasterDirectory(builder.build());
  }

  @Test
  void readsTheMasterOfTheApprentice() {
    UUID master = UUID.randomUUID();
    server
        .expect(requestTo("http://apprentices/internal/apprentis/" + apprentice + "/references"))
        .andRespond(
            withSuccess(
                "{\"masterId\":\"%s\",\"schoolId\":\"%s\"}".formatted(master, UUID.randomUUID()),
                MediaType.APPLICATION_JSON));

    assertThat(directory.masterUserIdOf(apprentice)).isEqualTo(master);
  }

  @Test
  void mapsAnUnknownApprenticeToNotFound() {
    server
        .expect(requestTo("http://apprentices/internal/apprentis/" + apprentice + "/references"))
        .andRespond(withResourceNotFound());

    assertThatThrownBy(() -> directory.masterUserIdOf(apprentice))
        .isInstanceOf(NotFoundException.class);
  }

  @Test
  void rejectsAnAnswerWithoutMaster() {
    server
        .expect(requestTo("http://apprentices/internal/apprentis/" + apprentice + "/references"))
        .andRespond(withSuccess("{}", MediaType.APPLICATION_JSON));

    assertThatThrownBy(() -> directory.masterUserIdOf(apprentice))
        .isInstanceOf(NotFoundException.class);
  }
}
