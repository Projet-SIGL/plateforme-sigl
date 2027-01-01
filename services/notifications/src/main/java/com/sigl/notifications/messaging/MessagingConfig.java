package com.sigl.notifications.messaging;

import org.springframework.amqp.core.Binding;
import org.springframework.amqp.core.BindingBuilder;
import org.springframework.amqp.core.Queue;
import org.springframework.amqp.core.QueueBuilder;
import org.springframework.amqp.core.TopicExchange;
import org.springframework.amqp.support.converter.Jackson2JsonMessageConverter;
import org.springframework.amqp.support.converter.MessageConverter;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;

/**
 * Declares the shared event exchange, this service's queue and its dead-letter queue. Producers
 * declare the same exchange, so whichever service starts first creates it. A routing key is bound
 * only together with the listener branch that handles it, so that an event is never queued before a
 * consumer exists for it.
 */
@Configuration
class MessagingConfig {

  @Bean
  TopicExchange eventsExchange(MessagingProperties properties) {
    return new TopicExchange(properties.exchange(), true, false);
  }

  /**
   * Messages rejected after the listener retries (see {@code spring.rabbitmq.listener.simple.retry})
   * go through the default exchange to the dead-letter queue, where they wait for analysis.
   */
  @Bean
  Queue notificationsQueue(MessagingProperties properties) {
    return QueueBuilder.durable(properties.queue())
        .deadLetterExchange("")
        .deadLetterRoutingKey(properties.deadLetterQueue())
        .build();
  }

  @Bean
  Queue notificationsDeadLetterQueue(MessagingProperties properties) {
    return QueueBuilder.durable(properties.deadLetterQueue()).build();
  }

  @Bean
  Binding summarySentBinding(Queue notificationsQueue, TopicExchange eventsExchange) {
    return BindingBuilder.bind(notificationsQueue).to(eventsExchange).with(RoutingKeys.SUMMARY_SENT);
  }

  @Bean
  Binding meetingScheduledBinding(Queue notificationsQueue, TopicExchange eventsExchange) {
    return BindingBuilder.bind(notificationsQueue)
        .to(eventsExchange)
        .with(RoutingKeys.MEETING_SCHEDULED);
  }

  @Bean
  Binding upcomingMilestoneBinding(Queue notificationsQueue, TopicExchange eventsExchange) {
    return BindingBuilder.bind(notificationsQueue)
        .to(eventsExchange)
        .with(RoutingKeys.MILESTONE_UPCOMING);
  }

  @Bean
  Binding assignmentDecidedBinding(Queue notificationsQueue, TopicExchange eventsExchange) {
    return BindingBuilder.bind(notificationsQueue)
        .to(eventsExchange)
        .with(RoutingKeys.ASSIGNMENT_DECIDED);
  }

  /** Event payloads are JSON (Part 2 §4). */
  @Bean
  MessageConverter jsonMessageConverter() {
    return new Jackson2JsonMessageConverter();
  }
}
