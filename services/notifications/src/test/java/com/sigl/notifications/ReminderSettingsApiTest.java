package com.sigl.notifications;

import static org.assertj.core.api.Assertions.assertThat;
import static org.springframework.security.test.web.servlet.request.SecurityMockMvcRequestPostProcessors.jwt;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.put;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.content;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

import com.sigl.notifications.infrastructure.ReminderSettingRepository;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.ValueSource;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.autoconfigure.web.servlet.AutoConfigureMockMvc;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.http.MediaType;
import org.springframework.security.core.authority.SimpleGrantedAuthority;
import org.springframework.test.context.DynamicPropertyRegistry;
import org.springframework.test.context.DynamicPropertySource;
import org.springframework.test.web.servlet.MockMvc;
import org.springframework.test.web.servlet.request.RequestPostProcessor;
import org.testcontainers.containers.MongoDBContainer;
import org.testcontainers.junit.jupiter.Container;
import org.testcontainers.junit.jupiter.Testcontainers;

/** A05 reminder settings, from the HTTP request to a real MongoDB. */
@SpringBootTest
@AutoConfigureMockMvc
@Testcontainers
class ReminderSettingsApiTest {

  private static final String URL = "/api/notifications/rappels";
  private static final String DEFAULTS =
      """
      [{"type":"MILESTONE_DUE","enabled":false,"leadDays":3},
       {"type":"MEETING_TOMORROW","enabled":false,"leadDays":1},
       {"type":"APPRAISAL_DUE","enabled":false,"leadDays":7}]
      """;
  private static final String UPDATED =
      """
      [{"type":"MILESTONE_DUE","enabled":true,"leadDays":5},
       {"type":"MEETING_TOMORROW","enabled":true,"leadDays":1},
       {"type":"APPRAISAL_DUE","enabled":false,"leadDays":14}]
      """;

  @Container static final MongoDBContainer MONGO = new MongoDBContainer("mongo:7");

  @DynamicPropertySource
  static void database(DynamicPropertyRegistry registry) {
    registry.add("spring.data.mongodb.uri", () -> MONGO.getReplicaSetUrl("db-notifications"));
  }

  @Autowired private MockMvc mvc;
  @Autowired private ReminderSettingRepository settings;

  @BeforeEach
  void noSettingSaved() {
    settings.deleteAll();
  }

  private static RequestPostProcessor as(String role) {
    return jwt().authorities(new SimpleGrantedAuthority("ROLE_" + role));
  }

  @Test
  void returnsTheDefaultsUntilAnAdministratorChangesThem() throws Exception {
    mvc.perform(get(URL).with(as("ADMIN")))
        .andExpect(status().isOk())
        .andExpect(content().json(DEFAULTS, true));
  }

  @Test
  void anAdministratorSwitchesRemindersOnAndSetsTheirLeadTime() throws Exception {
    mvc.perform(put(URL).with(as("ADMIN")).contentType(MediaType.APPLICATION_JSON).content(UPDATED))
        .andExpect(status().isOk())
        .andExpect(content().json(UPDATED, true));

    mvc.perform(get(URL).with(as("ADMIN"))).andExpect(content().json(UPDATED, true));
  }

  @Test
  void savingTwiceKeepsOneSettingPerType() throws Exception {
    for (String body : new String[] {UPDATED, DEFAULTS}) {
      mvc.perform(put(URL).with(as("ADMIN")).contentType(MediaType.APPLICATION_JSON).content(body))
          .andExpect(status().isOk());
    }

    assertThat(settings.count()).isEqualTo(3);
    mvc.perform(get(URL).with(as("ADMIN"))).andExpect(content().json(DEFAULTS, true));
  }

  @ParameterizedTest
  @ValueSource(
      strings = {
        "[]",
        "[null]",
        "{}",
        "[{\"type\":\"UNKNOWN\",\"enabled\":true,\"leadDays\":1}]",
        // Only one of the three types.
        "[{\"type\":\"MILESTONE_DUE\",\"enabled\":true,\"leadDays\":3}]",
        // The same type twice, MEETING_TOMORROW missing.
        "[{\"type\":\"MILESTONE_DUE\",\"enabled\":true,\"leadDays\":3},{\"type\":\"MILESTONE_DUE\",\"enabled\":true,\"leadDays\":4},{\"type\":\"APPRAISAL_DUE\",\"enabled\":true,\"leadDays\":7}]",
        // JalonProche is not published 8 days ahead.
        "[{\"type\":\"MILESTONE_DUE\",\"enabled\":true,\"leadDays\":8},{\"type\":\"MEETING_TOMORROW\",\"enabled\":true,\"leadDays\":1},{\"type\":\"APPRAISAL_DUE\",\"enabled\":true,\"leadDays\":7}]",
        // enabled is missing.
        "[{\"type\":\"MILESTONE_DUE\",\"leadDays\":3},{\"type\":\"MEETING_TOMORROW\",\"enabled\":true,\"leadDays\":1},{\"type\":\"APPRAISAL_DUE\",\"enabled\":true,\"leadDays\":7}]"
      })
  void rejectsInvalidSettingsAndSavesNothing(String body) throws Exception {
    mvc.perform(put(URL).with(as("ADMIN")).contentType(MediaType.APPLICATION_JSON).content(body))
        .andExpect(status().isBadRequest());

    assertThat(settings.count()).isZero();
  }

  @ParameterizedTest
  @ValueSource(strings = {"PROJECT_MANAGER", "MASTER", "HR", "APPRENTICE"})
  void otherRolesCanNeitherReadNorChangeTheSettings(String role) throws Exception {
    mvc.perform(get(URL).with(as(role))).andExpect(status().isForbidden());
    mvc.perform(put(URL).with(as(role)).contentType(MediaType.APPLICATION_JSON).content(UPDATED))
        .andExpect(status().isForbidden());

    assertThat(settings.count()).isZero();
  }

  @Test
  void requiresAToken() throws Exception {
    mvc.perform(get(URL)).andExpect(status().isUnauthorized());
  }
}
