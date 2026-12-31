package com.sigl.notifications;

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

  @Container static final MongoDBContainer MONGO = new MongoDBContainer("mongo:7");

  @Container
  static final RabbitMQContainer RABBIT = new RabbitMQContainer("rabbitmq:3-management");

  @DynamicPropertySource
  static void brokerAndDatabase(DynamicPropertyRegistry registry) {
    registry.add("spring.data.mongodb.uri", () -> MONGO.getReplicaSetUrl("db-notifications"));
    registry.add("spring.rabbitmq.addresses", RABBIT::getAmqpUrl);
  }
}
