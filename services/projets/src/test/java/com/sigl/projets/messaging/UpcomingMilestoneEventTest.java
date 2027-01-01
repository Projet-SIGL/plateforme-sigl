package com.sigl.projets.messaging;

import static org.assertj.core.api.Assertions.assertThat;

import com.fasterxml.jackson.databind.JsonNode;
import com.fasterxml.jackson.databind.ObjectMapper;
import com.sigl.projets.application.UpcomingMilestoneService;
import java.io.IOException;
import java.sql.Date;
import java.time.LocalDate;
import java.util.ArrayList;
import java.util.List;
import java.util.UUID;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.ValueSource;
import org.springframework.amqp.core.AmqpAdmin;
import org.springframework.amqp.core.BindingBuilder;
import org.springframework.amqp.core.Message;
import org.springframework.amqp.core.Queue;
import org.springframework.amqp.core.TopicExchange;
import org.springframework.amqp.rabbit.core.RabbitTemplate;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.test.context.DynamicPropertyRegistry;
import org.springframework.test.context.DynamicPropertySource;
import org.testcontainers.containers.PostgreSQLContainer;
import org.testcontainers.containers.RabbitMQContainer;
import org.testcontainers.junit.jupiter.Container;
import org.testcontainers.junit.jupiter.Testcontainers;

/** A05, producer side: from the milestone table to the JalonProche event on the broker. */
@SpringBootTest
@Testcontainers
class UpcomingMilestoneEventTest {

  private static final LocalDate TODAY = LocalDate.of(2027, 2, 1);
  private static final String QUEUE = "test-consumer";

  @Container
  static final PostgreSQLContainer<?> POSTGRES = new PostgreSQLContainer<>("postgres:16-alpine");

  @Container
  static final RabbitMQContainer RABBIT = new RabbitMQContainer("rabbitmq:3-management");

  @DynamicPropertySource
  static void brokerAndDatabase(DynamicPropertyRegistry registry) {
    registry.add("spring.datasource.url", POSTGRES::getJdbcUrl);
    registry.add("spring.datasource.username", POSTGRES::getUsername);
    registry.add("spring.datasource.password", POSTGRES::getPassword);
    registry.add("spring.rabbitmq.addresses", RABBIT::getAmqpUrl);
  }

  @Autowired private UpcomingMilestoneService service;
  @Autowired private JdbcTemplate jdbc;
  @Autowired private RabbitTemplate rabbit;
  @Autowired private AmqpAdmin amqpAdmin;
  @Autowired private TopicExchange eventsExchange;
  @Autowired private ObjectMapper objectMapper;

  private final UUID manager = UUID.randomUUID();

  @BeforeEach
  void emptyDatabaseAndQueue() {
    jdbc.update("DELETE FROM milestone");
    jdbc.update("DELETE FROM project");
    Queue queue = new Queue(QUEUE);
    amqpAdmin.declareQueue(queue);
    amqpAdmin.declareBinding(BindingBuilder.bind(queue).to(eventsExchange).with("jalon.proche"));
    amqpAdmin.purgeQueue(QUEUE, false);
  }

  @Test
  void publishesTheEventDescribedInTheSpecification() throws IOException {
    UUID project = insertProject("IN_PROGRESS");
    UUID milestone = insertMilestone(project, TODAY.plusDays(3), null);

    service.announce(TODAY);

    JsonNode event = receiveAll().getFirst();
    assertThat(event.get("eventId").asText()).isEqualTo(milestone + ":2027-02-01");
    assertThat(event.get("eventType").asText()).isEqualTo("JalonProche");
    assertThat(event.get("producer").asText()).isEqualTo("projets");
    assertThat(event.get("occurredAt").isTextual()).isTrue();
    assertThat(event.get("data"))
        .isEqualTo(
            objectMapper.readTree(
                """
                {"jalonId":"%s","projetId":"%s","chefProjetId":"%s","echeance":"2027-02-04"}
                """
                    .formatted(milestone, project, manager)));
  }

  @Test
  void announcesOnlyMilestonesDueInTheNextSevenDays() throws IOException {
    UUID project = insertProject("IN_PROGRESS");
    insertMilestone(project, TODAY.minusDays(1), null);
    insertMilestone(project, TODAY, null);
    UUID tomorrow = insertMilestone(project, TODAY.plusDays(1), null);
    UUID inSevenDays = insertMilestone(project, TODAY.plusDays(7), null);
    insertMilestone(project, TODAY.plusDays(8), null);

    service.announce(TODAY);

    assertThat(announcedMilestones()).containsExactly(tomorrow, inSevenDays);
  }

  @Test
  void ignoresAMilestoneAlreadyReached() throws IOException {
    insertMilestone(insertProject("IN_PROGRESS"), TODAY.plusDays(3), TODAY);

    assertThat(service.announce(TODAY)).isZero();
    assertThat(receiveAll()).isEmpty();
  }

  @ParameterizedTest
  @ValueSource(strings = {"SUSPENDED", "CLOSED", "ARCHIVED"})
  void ignoresTheMilestonesOfAProjectNobodyWorksOn(String status) {
    insertMilestone(insertProject(status), TODAY.plusDays(3), null);

    assertThat(service.announce(TODAY)).isZero();
  }

  private List<UUID> announcedMilestones() throws IOException {
    return receiveAll().stream()
        .map(event -> UUID.fromString(event.get("data").get("jalonId").asText()))
        .toList();
  }

  private List<JsonNode> receiveAll() throws IOException {
    List<JsonNode> events = new ArrayList<>();
    Message message;
    while ((message = rabbit.receive(QUEUE, 1000)) != null) {
      events.add(objectMapper.readTree(message.getBody()));
    }
    return events;
  }

  private UUID insertProject(String status) {
    UUID id = UUID.randomUUID();
    jdbc.update(
        """
        INSERT INTO project (id, manager_id, name, status, description, client,
                             start_date, end_date, visibility_level)
        VALUES (?, ?, ?, ?, 'description', 'client', ?, ?, 'INTERNAL_PUBLIC')
        """,
        id,
        manager,
        "Project " + id,
        status,
        Date.valueOf(TODAY.minusMonths(1)),
        Date.valueOf(TODAY.plusMonths(1)));
    return id;
  }

  private UUID insertMilestone(UUID project, LocalDate dueDate, LocalDate reachedAt) {
    UUID id = UUID.randomUUID();
    jdbc.update(
        "INSERT INTO milestone (id, project_id, label, due_date, reached_at) VALUES (?, ?, 'Demo', ?, ?)",
        id,
        project,
        Date.valueOf(dueDate),
        reachedAt == null ? null : Date.valueOf(reachedAt));
    return id;
  }
}
