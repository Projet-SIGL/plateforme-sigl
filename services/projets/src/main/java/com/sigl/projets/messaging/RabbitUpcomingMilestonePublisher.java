package com.sigl.projets.messaging;

import com.sigl.projets.application.UpcomingMilestone;
import com.sigl.projets.application.UpcomingMilestonePublisher;
import java.time.Clock;
import java.time.LocalDate;
import java.util.UUID;
import org.springframework.amqp.rabbit.core.RabbitTemplate;
import org.springframework.stereotype.Component;

@Component
class RabbitUpcomingMilestonePublisher implements UpcomingMilestonePublisher {

  static final String ROUTING_KEY = "jalon.proche";

  /** Event names stay in French (glossary, "Événement métier"). */
  static final String EVENT_TYPE = "JalonProche";

  private final RabbitTemplate rabbit;
  private final MessagingProperties properties;
  private final Clock clock;

  RabbitUpcomingMilestonePublisher(
      RabbitTemplate rabbit, MessagingProperties properties, Clock clock) {
    this.rabbit = rabbit;
    this.properties = properties;
    this.clock = clock;
  }

  /** The event id is stable within a day, so a second run on the same day is deduplicated. */
  @Override
  public void publish(UpcomingMilestone milestone, LocalDate today) {
    EventEnvelope<UpcomingMilestoneData> event =
        new EventEnvelope<>(
            milestone.milestoneId() + ":" + today,
            EVENT_TYPE,
            1,
            clock.instant(),
            "projets",
            UUID.randomUUID().toString(),
            new UpcomingMilestoneData(
                milestone.milestoneId(),
                milestone.projectId(),
                milestone.projectManagerId(),
                milestone.dueDate()));
    rabbit.convertAndSend(properties.exchange(), ROUTING_KEY, event);
  }
}
