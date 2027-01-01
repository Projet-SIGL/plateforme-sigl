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

  void saveOnce(Notification notification) {
    if (notifications.existsByEventIdAndRecipientId(
        notification.getEventId(), notification.getRecipientId())) {
      return;
    }
    try {
      notifications.save(notification);
    } catch (DuplicateKeyException concurrentDelivery) {
      // Another consumer stored the same notification between the check and the insert.
    }
  }
}
