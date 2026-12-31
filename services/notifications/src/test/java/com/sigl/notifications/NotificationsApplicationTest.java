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
import org.springframework.test.web.servlet.MockMvc;

/** Health, security and broker declarations of the running service. */
@AutoConfigureMockMvc
class NotificationsApplicationTest extends BrokerAndDatabaseTest {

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
