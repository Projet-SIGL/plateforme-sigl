package com.sigl.notifications.messaging;

import static org.assertj.core.api.Assertions.assertThat;
import static org.mockito.Mockito.when;

import com.fasterxml.jackson.databind.JsonNode;
import com.sigl.notifications.BrokerAndDatabaseTest;
import com.sigl.notifications.application.UserEmailDirectory;
import com.sigl.notifications.domain.ChannelChoice;
import com.sigl.notifications.domain.EmailStatus;
import com.sigl.notifications.domain.Notification;
import com.sigl.notifications.domain.NotificationCategory;
import com.sigl.notifications.domain.NotificationPreferences;
import com.sigl.notifications.infrastructure.NotificationPreferencesRepository;
import com.sigl.notifications.infrastructure.NotificationRepository;
import java.util.Arrays;
import java.util.List;
import java.util.Map;
import java.util.Optional;
import java.util.UUID;
import java.util.stream.Collectors;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.springframework.amqp.core.AmqpAdmin;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.test.context.DynamicPropertyRegistry;
import org.springframework.test.context.DynamicPropertySource;
import org.springframework.test.context.bean.override.mockito.MockitoBean;
import org.springframework.web.client.RestClient;
import org.testcontainers.containers.GenericContainer;
import org.testcontainers.junit.jupiter.Container;

/**
 * U04 acceptance criteria on RéunionPlanifiée, from the broker to MongoDB and to a real SMTP server.
 * Keycloak, which owns the addresses, is replaced by a mock.
 */
class MeetingScheduledNotificationTest extends BrokerAndDatabaseTest {

  private static final String ROUTING_KEY = "reunion.planifiee";
  private static final String APPRENTICE_EMAIL = "apprentice@example.invalid";
  private static final String MANAGER_EMAIL = "manager@example.invalid";

  private static final int SMTP_PORT = 1025;
  private static final int HTTP_PORT = 8025;

  /** Same mail catcher as the local stack (infra/docker-compose.yml). */
  @Container
  static final GenericContainer<?> MAILPIT =
      new GenericContainer<>("axllent/mailpit:v1.35.1").withExposedPorts(SMTP_PORT, HTTP_PORT);

  @DynamicPropertySource
  static void mailServer(DynamicPropertyRegistry registry) {
    registry.add("spring.mail.host", MAILPIT::getHost);
    registry.add("spring.mail.port", () -> MAILPIT.getMappedPort(SMTP_PORT));
  }

  @MockitoBean private UserEmailDirectory emails;
  @Autowired private AmqpAdmin amqpAdmin;
  @Autowired private NotificationRepository notifications;
  @Autowired private NotificationPreferencesRepository preferences;

  private final UUID project = UUID.randomUUID();
  private final UUID apprentice = UUID.randomUUID();
  private final UUID manager = UUID.randomUUID();

  @BeforeEach
  void setUp() {
    notifications.deleteAll();
    preferences.deleteAll();
    amqpAdmin.purgeQueue("notifications.dlq", false);
    mailpit().delete().uri("/api/v1/messages").retrieve().toBodilessEntity();
    when(emails.emailOf(apprentice)).thenReturn(Optional.of(APPRENTICE_EMAIL));
    when(emails.emailOf(manager)).thenReturn(Optional.of(MANAGER_EMAIL));
  }

  @Test
  void notifiesEveryParticipantWithTheParisTimeAndALinkToTheMeetings() throws InterruptedException {
    publish(ROUTING_KEY, meetingScheduled("evt-meeting", apprentice, manager));

    waitUntil(() -> notifications.count() == 2);
    assertThat(notifications.findAll())
        .extracting(Notification::getRecipientId)
        .containsExactlyInAnyOrder(apprentice, manager);
    assertThat(notifications.findAll())
        .allSatisfy(
            n -> {
              assertThat(n.getMessage())
                  .isEqualTo("Vous participez à une réunion le 14 mai 2030 à 10:00.");
              assertThat(n.getLink()).isEqualTo("/projets/" + project + "/reunions");
            });
  }

  @Test
  void writesToEveryParticipantWithAFullLink() throws InterruptedException {
    publish(ROUTING_KEY, meetingScheduled("evt-email", apprentice, manager));

    waitUntil(() -> recipientsOfSentEmails().size() == 2);
    assertThat(recipientsOfSentEmails()).containsExactlyInAnyOrder(APPRENTICE_EMAIL, MANAGER_EMAIL);
    assertThat(mailpit().get().uri("/view/latest.txt").retrieve().body(String.class))
        .contains("Vous participez à une réunion le 14 mai 2030 à 10:00.")
        .contains("http://localhost:5173/projets/" + project + "/reunions");
    waitUntil(
        () ->
            notifications.findAll().stream().allMatch(n -> n.getEmailStatus() == EmailStatus.SENT));
  }

  @Test
  void notifiesInThePlatformOnlyWhenTheEmailIsOffForMeetings() throws InterruptedException {
    chooseForMeetings(apprentice, new ChannelChoice(true, false));

    publish(ROUTING_KEY, meetingScheduled("evt-email-off", apprentice, manager));

    // Participants are handled in order: once the second has their e-mail, the first is settled.
    waitUntil(() -> recipientsOfSentEmails().contains(MANAGER_EMAIL));
    assertThat(recipientsOfSentEmails()).containsExactly(MANAGER_EMAIL);
    assertThat(notifications.findByRecipientId(apprentice))
        .singleElement()
        .satisfies(n -> assertThat(n.isInPlatform()).isTrue());
  }

  @Test
  void writesWithoutShowingAnythingInThePlatformWhenOnlyTheEmailIsOn() throws InterruptedException {
    chooseForMeetings(apprentice, new ChannelChoice(false, true));

    publish(ROUTING_KEY, meetingScheduled("evt-email-only", apprentice));

    waitUntil(() -> recipientsOfSentEmails().contains(APPRENTICE_EMAIL));
    assertThat(notifications.findByRecipientId(apprentice))
        .singleElement()
        .satisfies(n -> assertThat(n.isInPlatform()).isFalse());
  }

  @Test
  void skipsAParticipantWhoTurnedBothChannelsOffForMeetings() throws InterruptedException {
    chooseForMeetings(apprentice, new ChannelChoice(false, false));

    publish(ROUTING_KEY, meetingScheduled("evt-off", apprentice, manager));

    waitUntil(() -> recipientsOfSentEmails().contains(MANAGER_EMAIL));
    assertThat(recipientsOfSentEmails()).containsExactly(MANAGER_EMAIL);
    assertThat(notifications.findByRecipientId(apprentice)).isEmpty();
  }

  @Test
  void notifiesOncePerChannelWhenTheSameMeetingIsDeliveredTwice() throws InterruptedException {
    publish(ROUTING_KEY, meetingScheduled("evt-twice", apprentice));
    publish(ROUTING_KEY, meetingScheduled("evt-twice", apprentice));
    publish(ROUTING_KEY, meetingScheduled("evt-marker", manager));

    // The marker event is consumed after both deliveries, so the counts are final once it is sent.
    waitUntil(() -> recipientsOfSentEmails().contains(MANAGER_EMAIL));
    assertThat(notifications.findByRecipientId(apprentice)).hasSize(1);
    assertThat(recipientsOfSentEmails()).containsExactlyInAnyOrder(APPRENTICE_EMAIL, MANAGER_EMAIL);
  }

  @Test
  void sendsAMeetingWithoutParticipantsFieldToTheDeadLetterQueue() {
    publish(
        ROUTING_KEY,
        """
        {"eventId":"evt-broken","data":{"projetId":"%s","debut":"2030-05-14T08:00:00Z"}}
        """
            .formatted(project));

    assertThat(rabbit.receive("notifications.dlq", TIMEOUT.toMillis())).isNotNull();
    assertThat(notifications.count()).isZero();
  }

  private static RestClient mailpit() {
    return RestClient.create(
        "http://" + MAILPIT.getHost() + ":" + MAILPIT.getMappedPort(HTTP_PORT));
  }

  private static List<String> recipientsOfSentEmails() {
    JsonNode inbox = mailpit().get().uri("/api/v1/messages").retrieve().body(JsonNode.class);
    return inbox.get("messages").findValuesAsText("Address").stream()
        .filter(address -> !address.startsWith("no-reply@"))
        .toList();
  }

  private void chooseForMeetings(UUID user, ChannelChoice choice) {
    preferences.save(new NotificationPreferences(user, Map.of(NotificationCategory.MEETING, choice)));
  }

  private String meetingScheduled(String eventId, UUID... participants) {
    String ids =
        Arrays.stream(participants).map(id -> "\"" + id + "\"").collect(Collectors.joining(","));
    return """
        {"eventId":"%s","eventType":"RéunionPlanifiée","schemaVersion":1,
         "occurredAt":"2030-05-01T09:00:00Z","producer":"reunions-documents","correlationId":"c-1",
         "data":{"reunionId":"RE01","projetId":"%s","participants":[%s],
                 "debut":"2030-05-14T08:00:00Z","fin":"2030-05-14T09:00:00Z"}}
        """
        .formatted(eventId, project, ids);
  }
}
