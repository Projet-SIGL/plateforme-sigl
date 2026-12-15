package com.sigl.notifications.messaging;

import static org.assertj.core.api.Assertions.assertThat;
import static org.mockito.Mockito.when;

import com.sigl.notifications.application.SchoolContactDirectory;
import com.sigl.notifications.domain.Notification;
import com.sigl.notifications.infrastructure.NotificationRepository;
import java.nio.charset.StandardCharsets;
import java.time.Duration;
import java.util.List;
import java.util.UUID;
import java.util.function.BooleanSupplier;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.springframework.amqp.core.AmqpAdmin;
import org.springframework.amqp.core.Message;
import org.springframework.amqp.core.MessageBuilder;
import org.springframework.amqp.core.MessageProperties;
import org.springframework.amqp.rabbit.core.RabbitTemplate;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.test.annotation.DirtiesContext;
import org.springframework.test.context.DynamicPropertyRegistry;
import org.springframework.test.context.DynamicPropertySource;
import org.springframework.test.context.bean.override.mockito.MockitoBean;
import org.testcontainers.containers.MongoDBContainer;
import org.testcontainers.containers.RabbitMQContainer;
import org.testcontainers.junit.jupiter.Container;
import org.testcontainers.junit.jupiter.Testcontainers;

/** E04 acceptance criteria, from the broker to MongoDB. The Apprentis service is replaced by a mock. */
@SpringBootTest
// The containers stop with this class: a cached context would keep reconnecting to them.
@DirtiesContext
@Testcontainers
class SummarySentNotificationTest {

  private static final Duration TIMEOUT = Duration.ofSeconds(10);

  @Container static final MongoDBContainer MONGO = new MongoDBContainer("mongo:7");

  @Container
  static final RabbitMQContainer RABBIT = new RabbitMQContainer("rabbitmq:3-management");

  @DynamicPropertySource
  static void brokerAndDatabase(DynamicPropertyRegistry registry) {
    registry.add("spring.data.mongodb.uri", () -> MONGO.getReplicaSetUrl("db-notifications"));
    registry.add("spring.rabbitmq.addresses", RABBIT::getAmqpUrl);
  }

  @MockitoBean private SchoolContactDirectory schoolContacts;
  @Autowired private RabbitTemplate rabbit;
  @Autowired private AmqpAdmin amqpAdmin;
  @Autowired private NotificationRepository notifications;

  private final UUID apprentice = UUID.randomUUID();
  private final UUID school = UUID.randomUUID();
  private final UUID otherSchool = UUID.randomUUID();
  private final UUID tutor = UUID.randomUUID();
  private final UUID registrar = UUID.randomUUID();
  private final UUID otherSchoolTutor = UUID.randomUUID();

  @BeforeEach
  void setUp() {
    notifications.deleteAll();
    amqpAdmin.purgeQueue("notifications.dlq", false);
    when(schoolContacts.contactUserIdsOf(school)).thenReturn(List.of(tutor, registrar));
    when(schoolContacts.contactUserIdsOf(otherSchool)).thenReturn(List.of(otherSchoolTutor));
  }

  @Test
  void notifiesTheContactsOfTheSchoolWithALinkToTheSummary() throws InterruptedException {
    publish("fiche-synthese.transmise", summarySent("evt-sent", school));

    waitUntil(() -> notifications.count() == 2);
    assertThat(notifications.findAll())
        .extracting(Notification::getRecipientId)
        .containsExactlyInAnyOrder(tutor, registrar);
    assertThat(notifications.findAll())
        .allSatisfy(n -> assertThat(n.getLink()).isEqualTo("/apprentis/" + apprentice + "/evaluations"));
  }

  @Test
  void doesNotNotifyTheContactsOfAnotherSchool() throws InterruptedException {
    publish("fiche-synthese.transmise", summarySent("evt-other", school));

    waitUntil(() -> notifications.count() == 2);
    assertThat(notifications.findByRecipientId(otherSchoolTutor)).isEmpty();
  }

  @Test
  void sendsOneNotificationPerContactWhenTheSameEventIsDeliveredTwice() throws InterruptedException {
    publish("fiche-synthese.transmise", summarySent("evt-twice", school));
    publish("fiche-synthese.transmise", summarySent("evt-twice", school));
    publish("fiche-synthese.transmise", summarySent("evt-marker", otherSchool));

    // The marker event is consumed after both deliveries, so the count is final once it is stored.
    waitUntil(() -> !notifications.findByRecipientId(otherSchoolTutor).isEmpty());
    assertThat(notifications.findByRecipientId(tutor)).hasSize(1);
    assertThat(notifications.findByRecipientId(registrar)).hasSize(1);
  }

  @Test
  void ignoresASummaryThatIsOnlyGenerated() throws InterruptedException {
    publish("fiche-synthese.generee", generated("evt-generated"));
    publish("fiche-synthese.transmise", summarySent("evt-marker-2", otherSchool));

    waitUntil(() -> notifications.count() == 1);
    assertThat(notifications.findByRecipientId(tutor)).isEmpty();
    assertThat(notifications.findByRecipientId(registrar)).isEmpty();
  }

  @Test
  void sendsAnUnreadableEventToTheDeadLetterQueue() throws InterruptedException {
    publish("fiche-synthese.transmise", "{\"eventType\":\"FicheSyntheseTransmise\"}");

    Message dead = rabbit.receive("notifications.dlq", TIMEOUT.toMillis());
    assertThat(dead).isNotNull();
    assertThat(notifications.count()).isZero();
  }

  private static void waitUntil(BooleanSupplier condition) throws InterruptedException {
    long deadline = System.nanoTime() + TIMEOUT.toNanos();
    while (!condition.getAsBoolean()) {
      assertThat(System.nanoTime()).as("condition met within %s", TIMEOUT).isLessThan(deadline);
      Thread.sleep(50);
    }
  }

  private void publish(String routingKey, String json) {
    MessageProperties properties = new MessageProperties();
    properties.setContentType(MessageProperties.CONTENT_TYPE_JSON);
    rabbit.send(
        "sigl.events",
        routingKey,
        MessageBuilder.withBody(json.getBytes(StandardCharsets.UTF_8))
            .andProperties(properties)
            .build());
  }

  private String summarySent(String eventId, UUID schoolId) {
    return """
        {"eventId":"%s","eventType":"FicheSyntheseTransmise","schemaVersion":1,
         "occurredAt":"2027-02-01T09:00:00Z","producer":"appreciations","correlationId":"c-1",
         "data":{"ficheId":"%s","apprentiId":"%s","ecoleId":"%s"}}
        """
        .formatted(eventId, UUID.randomUUID(), apprentice, schoolId);
  }

  private String generated(String eventId) {
    return """
        {"eventId":"%s","eventType":"FicheSyntheseGeneree","schemaVersion":1,
         "occurredAt":"2027-02-01T09:00:00Z","producer":"appreciations","correlationId":"c-2",
         "data":{"ficheId":"%s","apprentiId":"%s","periode":"2027-S1"}}
        """
        .formatted(eventId, UUID.randomUUID(), apprentice);
  }
}
