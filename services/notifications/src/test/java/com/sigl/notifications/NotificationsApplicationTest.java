package com.sigl.notifications;

import static org.assertj.core.api.Assertions.assertThat;
import static org.springframework.security.test.web.servlet.request.SecurityMockMvcRequestPostProcessors.jwt;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

import org.junit.jupiter.api.Test;
import org.springframework.amqp.core.AmqpAdmin;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.autoconfigure.web.servlet.AutoConfigureMockMvc;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.test.annotation.DirtiesContext;
import org.springframework.test.context.DynamicPropertyRegistry;
import org.springframework.test.context.DynamicPropertySource;
import org.springframework.test.web.servlet.MockMvc;
import org.testcontainers.containers.MongoDBContainer;
import org.testcontainers.containers.RabbitMQContainer;
import org.testcontainers.junit.jupiter.Container;
import org.testcontainers.junit.jupiter.Testcontainers;

/** Starts the whole service against real MongoDB and RabbitMQ (images from Part 5). */
@SpringBootTest
@AutoConfigureMockMvc
// The containers stop with this class: a cached context would keep reconnecting to them.
@DirtiesContext
@Testcontainers
class NotificationsApplicationTest {

  @Container static final MongoDBContainer MONGO = new MongoDBContainer("mongo:7");

  @Container
  static final RabbitMQContainer RABBIT = new RabbitMQContainer("rabbitmq:3-management");

  @DynamicPropertySource
  static void brokerAndDatabase(DynamicPropertyRegistry registry) {
    registry.add("spring.data.mongodb.uri", () -> MONGO.getReplicaSetUrl("db-notifications"));
    registry.add("spring.rabbitmq.addresses", RABBIT::getAmqpUrl);
  }

  @Autowired private MockMvc mvc;
  @Autowired private AmqpAdmin amqpAdmin;

  @Test
  void healthIsPublicAndUpWhenMongoAndRabbitAreReachable() throws Exception {
    mvc.perform(get("/actuator/health"))
        .andExpect(status().isOk())
        .andExpect(jsonPath("$.status").value("UP"));
  }

  @Test
  void apiRequiresAToken() throws Exception {
    mvc.perform(get("/api/notifications")).andExpect(status().isUnauthorized());
  }

  @Test
  void internalEndpointsAreDeniedToUsers() throws Exception {
    mvc.perform(get("/internal/anything").with(jwt())).andExpect(status().isForbidden());
  }

  @Test
  void declaresTheNotificationsQueue() {
    assertThat(amqpAdmin.getQueueProperties("notifications")).isNotNull();
  }
}
