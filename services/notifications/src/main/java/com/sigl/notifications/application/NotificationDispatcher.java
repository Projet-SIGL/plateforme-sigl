package com.sigl.notifications.application;

import com.sigl.notifications.domain.Notification;
import com.sigl.notifications.domain.NotificationPreferences;
import com.sigl.notifications.infrastructure.NotificationPreferencesRepository;
import java.time.Clock;
import java.time.Instant;
import java.util.LinkedHashSet;
import java.util.UUID;
import org.springframework.stereotype.Service;

/**
 * Single way out for every configurable notification: applies the preferences of each recipient
 * (U04) and never notifies them twice for the same event (RT-16). Calling it again after a partial
 * failure completes the remaining recipients.
 */
@Service
public class NotificationDispatcher {

  private final NotificationPreferencesRepository preferences;
  private final NotificationStore store;
  private final Clock clock;

  NotificationDispatcher(
      NotificationPreferencesRepository preferences, NotificationStore store, Clock clock) {
    this.preferences = preferences;
    this.store = store;
    this.clock = clock;
  }

  public void dispatch(NotificationRequest request) {
    Instant now = clock.instant();
    for (UUID recipientId : new LinkedHashSet<>(request.recipientIds())) {
      NotificationPreferences chosen =
          preferences
              .findById(recipientId)
              .orElseGet(() -> NotificationPreferences.defaultsFor(recipientId));
      if (chosen.choiceFor(request.category()).inPlatform()) {
        store.saveOnce(
            new Notification(
                recipientId,
                request.eventId(),
                request.eventType(),
                request.message(),
                request.link(),
                now));
      }
    }
  }
}
