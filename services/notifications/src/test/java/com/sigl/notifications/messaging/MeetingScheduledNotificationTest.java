package com.sigl.notifications.messaging;

import static org.assertj.core.api.Assertions.assertThat;

import com.sigl.notifications.BrokerAndDatabaseTest;
import com.sigl.notifications.domain.ChannelChoice;
import com.sigl.notifications.domain.Notification;
import com.sigl.notifications.domain.NotificationCategory;
import com.sigl.notifications.domain.NotificationPreferences;
import com.sigl.notifications.infrastructure.NotificationPreferencesRepository;
import com.sigl.notifications.infrastructure.NotificationRepository;
import java.util.Arrays;
import java.util.Map;
import java.util.UUID;
import java.util.stream.Collectors;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.springframework.amqp.core.AmqpAdmin;
import org.springframework.beans.factory.annotation.Autowired;

/** U04 acceptance criteria on RéunionPlanifiée, from the broker to MongoDB. */
class MeetingScheduledNotificationTest extends BrokerAndDatabaseTest {

  private static final String ROUTING_KEY = "reunion.planifiee";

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
  void stillNotifiesInThePlatformWhenOnlyTheEmailIsOff() throws InterruptedException {
    chooseForMeetings(apprentice, new ChannelChoice(true, false));

    publish(ROUTING_KEY, meetingScheduled("evt-email-off", apprentice));

    waitUntil(() -> notifications.findByRecipientId(apprentice).size() == 1);
  }

  @Test
  void skipsAParticipantWhoTurnedThePlatformOffForMeetings() throws InterruptedException {
    chooseForMeetings(apprentice, new ChannelChoice(false, false));

    publish(ROUTING_KEY, meetingScheduled("evt-off", apprentice, manager));

    // Participants are handled in order, so the first one is settled once the second is stored.
    waitUntil(() -> !notifications.findByRecipientId(manager).isEmpty());
    assertThat(notifications.findByRecipientId(apprentice)).isEmpty();
  }

  @Test
  void sendsOneNotificationWhenTheSameMeetingIsDeliveredTwice() throws InterruptedException {
    publish(ROUTING_KEY, meetingScheduled("evt-twice", apprentice));
    publish(ROUTING_KEY, meetingScheduled("evt-twice", apprentice));
    publish(ROUTING_KEY, meetingScheduled("evt-marker", manager));

    // The marker event is consumed after both deliveries, so the count is final once it is stored.
    waitUntil(() -> !notifications.findByRecipientId(manager).isEmpty());
    assertThat(notifications.findByRecipientId(apprentice)).hasSize(1);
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
