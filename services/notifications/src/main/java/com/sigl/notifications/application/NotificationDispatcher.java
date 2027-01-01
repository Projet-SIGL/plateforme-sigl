package com.sigl.notifications.application;

import com.sigl.notifications.domain.ChannelChoice;
import com.sigl.notifications.domain.EmailStatus;
import com.sigl.notifications.domain.Notification;
import com.sigl.notifications.domain.NotificationPreferences;
import com.sigl.notifications.infrastructure.NotificationPreferencesRepository;
import com.sigl.notifications.infrastructure.NotificationRepository;
import java.time.Clock;
import java.time.Instant;
import java.util.LinkedHashSet;
import java.util.Optional;
import java.util.UUID;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.stereotype.Service;

/**
 * Single way out for every configurable notification: applies the preferences of each recipient
 * (U04) and never notifies them twice for the same event (RT-16).
 *
 * <p>The notification is stored before its e-mail is sent, with the status of that e-mail. Calling
 * {@link #dispatch} again with the same event id therefore completes what failed, and nothing else.
 * Only a crash between the SMTP delivery and the status update can send an e-mail twice.
 */
@Service
public class NotificationDispatcher {

  private static final Logger LOG = LoggerFactory.getLogger(NotificationDispatcher.class);

  private final NotificationPreferencesRepository preferences;
  private final NotificationRepository notifications;
  private final NotificationStore store;
  private final UserEmailDirectory emails;
  private final EmailSender emailSender;
  private final Clock clock;

  NotificationDispatcher(
      NotificationPreferencesRepository preferences,
      NotificationRepository notifications,
      NotificationStore store,
      UserEmailDirectory emails,
      EmailSender emailSender,
      Clock clock) {
    this.preferences = preferences;
    this.notifications = notifications;
    this.store = store;
    this.emails = emails;
    this.emailSender = emailSender;
    this.clock = clock;
  }

  /**
   * @throws RuntimeException the first failure, once every other recipient has been handled, so
   *     that the caller (the broker listener) retries
   */
  public void dispatch(NotificationRequest request) {
    Instant now = clock.instant();
    RuntimeException firstFailure = null;
    for (UUID recipientId : new LinkedHashSet<>(request.recipientIds())) {
      try {
        notify(recipientId, request, now);
      } catch (RuntimeException e) {
        LOG.warn("Event {}: a recipient could not be notified", request.eventId(), e);
        if (firstFailure == null) {
          firstFailure = e;
        }
      }
    }
    if (firstFailure != null) {
      throw firstFailure;
    }
  }

  private void notify(UUID recipientId, NotificationRequest request, Instant now) {
    ChannelChoice channels =
        preferences
            .findById(recipientId)
            .orElseGet(() -> NotificationPreferences.defaultsFor(recipientId))
            .choiceFor(request.category());
    if (!channels.inPlatform() && !channels.email()) {
      return;
    }
    Notification notification =
        store.saveOnce(
            new Notification(
                recipientId,
                request.eventId(),
                request.eventType(),
                request.message(),
                request.link(),
                now,
                channels));
    if (notification.getEmailStatus() == EmailStatus.PENDING) {
      sendEmail(notification);
    }
  }

  private void sendEmail(Notification notification) {
    Optional<String> address = emails.emailOf(notification.getRecipientId());
    address.ifPresent(
        to -> emailSender.send(to, notification.getMessage(), notification.getLink()));
    notifications.findAndSetEmailStatusById(
        notification.getId(), address.isPresent() ? EmailStatus.SENT : EmailStatus.NO_ADDRESS);
  }
}
