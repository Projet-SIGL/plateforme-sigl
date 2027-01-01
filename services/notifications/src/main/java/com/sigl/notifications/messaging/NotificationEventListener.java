package com.sigl.notifications.messaging;

import com.fasterxml.jackson.databind.JavaType;
import com.fasterxml.jackson.databind.ObjectMapper;
import com.sigl.notifications.application.MeetingNotificationService;
import com.sigl.notifications.application.SummaryNotificationService;
import java.io.IOException;
import org.springframework.amqp.AmqpRejectAndDontRequeueException;
import org.springframework.amqp.core.Message;
import org.springframework.amqp.rabbit.annotation.RabbitListener;
import org.springframework.stereotype.Component;

/**
 * Single consumer of the service queue. Every event type arrives on the same queue (one queue per
 * consuming service), so the routing key, not a Java type header set by the producer, selects the
 * payload type and the use case. Each notification story adds its routing key here.
 */
@Component
class NotificationEventListener {

  private final ObjectMapper objectMapper;
  private final SummaryNotificationService summaryNotifications;
  private final MeetingNotificationService meetingNotifications;

  NotificationEventListener(
      ObjectMapper objectMapper,
      SummaryNotificationService summaryNotifications,
      MeetingNotificationService meetingNotifications) {
    this.objectMapper = objectMapper;
    this.summaryNotifications = summaryNotifications;
    this.meetingNotifications = meetingNotifications;
  }

  @RabbitListener(queues = "${sigl.messaging.queue}")
  void onEvent(Message message) {
    String routingKey = message.getMessageProperties().getReceivedRoutingKey();
    switch (routingKey) {
      case RoutingKeys.SUMMARY_SENT -> onSummarySent(read(message, SummarySentData.class));
      case RoutingKeys.MEETING_SCHEDULED ->
          onMeetingScheduled(read(message, MeetingScheduledData.class));
      default ->
          throw new AmqpRejectAndDontRequeueException("No handler for routing key " + routingKey);
    }
  }

  private void onSummarySent(EventEnvelope<SummarySentData> event) {
    SummarySentData data = event.data();
    if (data.apprenticeId() == null || data.schoolId() == null) {
      throw new AmqpRejectAndDontRequeueException("FicheSyntheseTransmise without apprentiId or ecoleId");
    }
    summaryNotifications.notifySummarySent(event.eventId(), data.apprenticeId(), data.schoolId());
  }

  private void onMeetingScheduled(EventEnvelope<MeetingScheduledData> event) {
    MeetingScheduledData data = event.data();
    if (data.projectId() == null || data.participantIds() == null || data.startAt() == null) {
      throw new AmqpRejectAndDontRequeueException(
          "RéunionPlanifiée without projetId, participants or debut");
    }
    meetingNotifications.notifyMeetingScheduled(
        event.eventId(), data.projectId(), data.participantIds(), data.startAt());
  }

  private <T> EventEnvelope<T> read(Message message, Class<T> dataType) {
    JavaType type =
        objectMapper.getTypeFactory().constructParametricType(EventEnvelope.class, dataType);
    EventEnvelope<T> event;
    try {
      event = objectMapper.readValue(message.getBody(), type);
    } catch (IOException e) {
      throw new AmqpRejectAndDontRequeueException("Unreadable event payload", e);
    }
    if (event.eventId() == null || event.eventId().isBlank() || event.data() == null) {
      throw new AmqpRejectAndDontRequeueException("Event without eventId or data");
    }
    return event;
  }
}
