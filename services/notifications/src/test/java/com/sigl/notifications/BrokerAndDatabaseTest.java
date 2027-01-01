package com.sigl.notifications;

import static org.assertj.core.api.Assertions.assertThat;

import java.nio.charset.StandardCharsets;
import java.time.Duration;
import java.util.function.BooleanSupplier;
import org.springframework.amqp.core.MessageBuilder;
import org.springframework.amqp.core.MessageProperties;
import org.springframework.amqp.rabbit.core.RabbitTemplate;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.test.annotation.DirtiesContext;
import org.springframework.test.context.DynamicPropertyRegistry;
import org.springframework.test.context.DynamicPropertySource;
import org.testcontainers.containers.MongoDBContainer;
import org.testcontainers.containers.RabbitMQContainer;
import org.testcontainers.junit.jupiter.Container;
import org.testcontainers.junit.jupiter.Testcontainers;

/**
 * Starts the whole service against real MongoDB and RabbitMQ (images from Part 5). The containers
 * stop with each test class, so a cached context would keep reconnecting to them: hence the dirty
 * context.
 */
@SpringBootTest
@DirtiesContext
@Testcontainers
public abstract class BrokerAndDatabaseTest {

  protected static final Duration TIMEOUT = Duration.ofSeconds(10);

  @Container static final MongoDBContainer MONGO = new MongoDBContainer("mongo:7");

  @Container
  static final RabbitMQContainer RABBIT = new RabbitMQContainer("rabbitmq:3-management");

  @Autowired protected RabbitTemplate rabbit;

  @DynamicPropertySource
  static void brokerAndDatabase(DynamicPropertyRegistry registry) {
    registry.add("spring.data.mongodb.uri", () -> MONGO.getReplicaSetUrl("db-notifications"));
    registry.add("spring.rabbitmq.addresses", RABBIT::getAmqpUrl);
  }

  protected static void waitUntil(BooleanSupplier condition) throws InterruptedException {
    long deadline = System.nanoTime() + TIMEOUT.toNanos();
    while (!condition.getAsBoolean()) {
      assertThat(System.nanoTime()).as("condition met within %s", TIMEOUT).isLessThan(deadline);
      Thread.sleep(50);
    }
  }

  protected void publish(String routingKey, String json) {
    MessageProperties properties = new MessageProperties();
    properties.setContentType(MessageProperties.CONTENT_TYPE_JSON);
    rabbit.send(
        "sigl.events",
        routingKey,
        MessageBuilder.withBody(json.getBytes(StandardCharsets.UTF_8))
            .andProperties(properties)
            .build());
  }
}
