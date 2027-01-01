package com.sigl.notifications.application;

import com.sigl.notifications.domain.ForbiddenActionException;
import com.sigl.notifications.domain.NotFoundException;
import com.sigl.notifications.domain.Notification;
import com.sigl.notifications.infrastructure.NotificationRepository;
import java.util.List;
import java.util.UUID;
import org.springframework.stereotype.Service;

/** A user reads their own notifications, never those of someone else (RT-19). */
@Service
public class NotificationService {

  private final NotificationRepository notifications;

  NotificationService(NotificationRepository notifications) {
    this.notifications = notifications;
  }

  public List<Notification> latestOf(UUID userId) {
    return notifications.findTop100ByRecipientIdAndInPlatformTrueOrderByCreatedAtDesc(userId);
  }

  public Notification markRead(UUID userId, String notificationId) {
    Notification notification =
        notifications
            .findById(notificationId)
            .orElseThrow(() -> new NotFoundException("Notification not found"));
    if (!notification.getRecipientId().equals(userId)) {
      throw new ForbiddenActionException("This notification belongs to another user");
    }
    notifications.findAndMarkReadById(notificationId);
    notification.markRead();
    return notification;
  }
}
