package com.sigl.notifications.api;

import static org.hamcrest.Matchers.contains;
import static org.springframework.security.test.web.servlet.request.SecurityMockMvcRequestPostProcessors.jwt;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.patch;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.put;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.content;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

import com.sigl.notifications.BrokerAndDatabaseTest;
import com.sigl.notifications.domain.ChannelChoice;
import com.sigl.notifications.domain.Notification;
import com.sigl.notifications.infrastructure.NotificationPreferencesRepository;
import com.sigl.notifications.infrastructure.NotificationRepository;
import java.time.Instant;
import java.util.UUID;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.ValueSource;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.autoconfigure.web.servlet.AutoConfigureMockMvc;
import org.springframework.http.MediaType;
import org.springframework.test.web.servlet.MockMvc;
import org.springframework.test.web.servlet.request.MockHttpServletRequestBuilder;
import org.springframework.test.web.servlet.request.RequestPostProcessor;

/** U04 routes: each user reaches their own preferences and notifications only (RT-19). */
@AutoConfigureMockMvc
class NotificationApiTest extends BrokerAndDatabaseTest {

  private static final String PREFERENCES = "/api/notifications/preferences";

  private static final String MEETING_EMAIL_OFF =
      """
      {"preferences":[
        {"category":"ASSIGNMENT","inPlatform":true,"email":true},
        {"category":"MEETING","inPlatform":true,"email":false},
        {"category":"MILESTONE","inPlatform":false,"email":true},
        {"category":"DOCUMENT","inPlatform":true,"email":true},
        {"category":"APPRAISAL","inPlatform":false,"email":false}]}
      """;

  @Autowired private MockMvc mvc;
  @Autowired private NotificationRepository notifications;
  @Autowired private NotificationPreferencesRepository preferences;

  private final UUID user = UUID.randomUUID();
  private final UUID otherUser = UUID.randomUUID();

  @BeforeEach
  void setUp() {
    notifications.deleteAll();
    preferences.deleteAll();
  }

  @Test
  void bothChannelsAreOnForEveryCategoryByDefault() throws Exception {
    mvc.perform(get(PREFERENCES).with(as(user)))
        .andExpect(status().isOk())
        .andExpect(
            jsonPath("$.preferences[*].category")
                .value(contains("ASSIGNMENT", "MEETING", "MILESTONE", "DOCUMENT", "APPRAISAL")))
        .andExpect(jsonPath("$.preferences[*].inPlatform").value(contains(true, true, true, true, true)))
        .andExpect(jsonPath("$.preferences[*].email").value(contains(true, true, true, true, true)));
  }

  @Test
  void savesTheChoiceOfEachCategoryForThisUserOnly() throws Exception {
    mvc.perform(save(MEETING_EMAIL_OFF))
        .andExpect(status().isOk())
        .andExpect(content().json(MEETING_EMAIL_OFF));

    mvc.perform(get(PREFERENCES).with(as(user))).andExpect(content().json(MEETING_EMAIL_OFF));
    mvc.perform(get(PREFERENCES).with(as(otherUser)))
        .andExpect(jsonPath("$.preferences[1].email").value(true));
  }

  @ParameterizedTest
  @ValueSource(
      strings = {
        "{}",
        "{\"preferences\":[null]}",
        // Only one category
        "{\"preferences\":[{\"category\":\"MEETING\",\"inPlatform\":true,\"email\":true}]}",
        // Same category twice
        "{\"preferences\":[{\"category\":\"MEETING\",\"inPlatform\":true,\"email\":true},"
            + "{\"category\":\"MEETING\",\"inPlatform\":true,\"email\":false}]}",
        // Missing channel
        "{\"preferences\":[{\"category\":\"MEETING\",\"inPlatform\":true}]}",
        // Unknown category
        "{\"preferences\":[{\"category\":\"LUNCH\",\"inPlatform\":true,\"email\":true}]}",
        "not json"
      })
  void refusesAnInvalidBodyAndKeepsThePreferences(String body) throws Exception {
    mvc.perform(save(MEETING_EMAIL_OFF)).andExpect(status().isOk());

    mvc.perform(save(body)).andExpect(status().isBadRequest());

    mvc.perform(get(PREFERENCES).with(as(user))).andExpect(content().json(MEETING_EMAIL_OFF));
  }

  @Test
  void preferencesRequireAToken() throws Exception {
    mvc.perform(get(PREFERENCES)).andExpect(status().isUnauthorized());
    mvc.perform(put(PREFERENCES).contentType(MediaType.APPLICATION_JSON).content(MEETING_EMAIL_OFF))
        .andExpect(status().isUnauthorized());
  }

  @Test
  void listsOnlyMyNotificationsMostRecentFirst() throws Exception {
    stored(user, "evt-old", "2027-02-01T09:00:00Z");
    stored(user, "evt-new", "2027-02-02T09:00:00Z");
    stored(otherUser, "evt-other", "2027-02-03T09:00:00Z");

    mvc.perform(get("/api/notifications").with(as(user)))
        .andExpect(status().isOk())
        .andExpect(jsonPath("$[*].message").value(contains("evt-new", "evt-old")))
        .andExpect(jsonPath("$[0].read").value(false));
  }

  @Test
  void marksMyNotificationAsRead() throws Exception {
    String id = stored(user, "evt-1", "2027-02-01T09:00:00Z");

    mvc.perform(patch("/api/notifications/{id}/lecture", id).with(as(user)))
        .andExpect(status().isOk())
        .andExpect(jsonPath("$.read").value(true));

    mvc.perform(get("/api/notifications").with(as(user)))
        .andExpect(jsonPath("$[0].read").value(true));
  }

  @Test
  void refusesToMarkTheNotificationOfAnotherUser() throws Exception {
    String id = stored(otherUser, "evt-1", "2027-02-01T09:00:00Z");

    mvc.perform(patch("/api/notifications/{id}/lecture", id).with(as(user)))
        .andExpect(status().isForbidden());

    mvc.perform(get("/api/notifications").with(as(otherUser)))
        .andExpect(jsonPath("$[0].read").value(false));
  }

  @Test
  void answers404ForAnUnknownNotification() throws Exception {
    mvc.perform(patch("/api/notifications/unknown/lecture").with(as(user)))
        .andExpect(status().isNotFound());
  }

  private MockHttpServletRequestBuilder save(String body) {
    return put(PREFERENCES).with(as(user)).contentType(MediaType.APPLICATION_JSON).content(body);
  }

  private static RequestPostProcessor as(UUID userId) {
    return jwt().jwt(token -> token.subject(userId.toString()));
  }

  @Test
  void hidesANotificationWantedByEmailOnly() throws Exception {
    stored(user, "evt-email-only", "2027-02-01T09:00:00Z", new ChannelChoice(false, true));

    mvc.perform(get("/api/notifications").with(as(user))).andExpect(jsonPath("$").isEmpty());
  }

  private String stored(UUID recipient, String eventId, String createdAt) {
    return stored(recipient, eventId, createdAt, ChannelChoice.PLATFORM_ONLY);
  }

  private String stored(UUID recipient, String eventId, String createdAt, ChannelChoice channels) {
    return notifications
        .save(
            new Notification(
                recipient,
                eventId,
                "RéunionPlanifiée",
                eventId,
                "/projets",
                Instant.parse(createdAt),
                channels))
        .getId();
  }
}
