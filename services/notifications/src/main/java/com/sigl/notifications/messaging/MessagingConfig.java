package com.sigl.notifications.messaging;

import org.springframework.amqp.core.Queue;
import org.springframework.amqp.core.QueueBuilder;
import org.springframework.amqp.core.TopicExchange;
import org.springframework.amqp.support.converter.Jackson2JsonMessageConverter;
import org.springframework.amqp.support.converter.MessageConverter;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;

/**
 * Declares the shared event exchange and this service's queue. Producers declare the same
 * exchange, so whichever service starts first creates it. Bindings to routing keys are added by
 * each notification story together with its listener, so that an event is never queued before a
 * consumer exists for it.
 */
@Configuration
class MessagingConfig {

  @Bean
  TopicExchange eventsExchange(MessagingProperties properties) {
    return new TopicExchange(properties.exchange(), true, false);
  }

  @Bean
  Queue notificationsQueue(MessagingProperties properties) {
    return QueueBuilder.durable(properties.queue()).build();
  }

  /** Event payloads are JSON (Part 2 §4); Spring Boot applies this converter to listeners. */
  @Bean
  MessageConverter jsonMessageConverter() {
    return new Jackson2JsonMessageConverter();
  }
}
