package com.sigl.projets.messaging;

import com.fasterxml.jackson.databind.ObjectMapper;
import java.time.Clock;
import org.springframework.amqp.core.TopicExchange;
import org.springframework.amqp.support.converter.Jackson2JsonMessageConverter;
import org.springframework.amqp.support.converter.MessageConverter;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;
import org.springframework.scheduling.annotation.EnableScheduling;

/** Consumers declare the same exchange, so whichever service starts first creates it. */
@Configuration
@EnableScheduling
class MessagingConfig {

  @Bean
  TopicExchange eventsExchange(MessagingProperties properties) {
    return new TopicExchange(properties.exchange(), true, false);
  }

  /** Spring Boot's ObjectMapper writes dates as ISO-8601 text, as the event table requires. */
  @Bean
  MessageConverter jsonMessageConverter(ObjectMapper objectMapper) {
    return new Jackson2JsonMessageConverter(objectMapper);
  }

  @Bean
  Clock clock() {
    return Clock.systemUTC();
  }
}
