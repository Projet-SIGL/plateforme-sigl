package com.sigl.notifications.application;

import com.sigl.notifications.domain.Notification;
import com.sigl.notifications.infrastructure.NotificationRepository;
import org.springframework.dao.DuplicateKeyException;
import org.springframework.stereotype.Component;

/** Stores at most one notification per (event, recipient), however often the event is delivered. */
@Component
class NotificationStore {

  private final NotificationRepository notifications;

  NotificationStore(NotificationRepository notifications) {
    this.notifications = notifications;
  }

  /** Returns the notification already stored for this event and recipient, if any. */
  Notification saveOnce(Notification notification) {
    String eventId = notification.getEventId();
    return notifications
        .findByEventIdAndRecipientId(eventId, notification.getRecipientId())
        .orElseGet(() -> insert(notification));
  }

  private Notification insert(Notification notification) {
    try {
      return notifications.save(notification);
    } catch (DuplicateKeyException concurrentDelivery) {
      // Another consumer stored the same notification between the check and the insert.
      return notifications
          .findByEventIdAndRecipientId(notification.getEventId(), notification.getRecipientId())
          .orElseThrow(() -> concurrentDelivery);
    }
  }
}
