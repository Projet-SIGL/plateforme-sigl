package com.sigl.notifications.application;

import com.sigl.notifications.domain.ChannelChoice;
import com.sigl.notifications.domain.InvalidRequestException;
import com.sigl.notifications.domain.NotificationCategory;
import com.sigl.notifications.domain.NotificationPreferences;
import com.sigl.notifications.infrastructure.NotificationPreferencesRepository;
import java.util.Map;
import java.util.UUID;
import org.springframework.stereotype.Service;

/** U04: a user reads and replaces their own preferences. */
@Service
public class NotificationPreferencesService {

  private final NotificationPreferencesRepository preferences;

  NotificationPreferencesService(NotificationPreferencesRepository preferences) {
    this.preferences = preferences;
  }

  public NotificationPreferences of(UUID userId) {
    return preferences
        .findById(userId)
        .orElseGet(() -> NotificationPreferences.defaultsFor(userId));
  }

  /** Every category is required, so that a forgotten one is never silently reset. */
  public NotificationPreferences replace(
      UUID userId, Map<NotificationCategory, ChannelChoice> choices) {
    if (choices.size() != NotificationCategory.values().length) {
      throw new InvalidRequestException("Every category must be given once");
    }
    return preferences.save(new NotificationPreferences(userId, choices));
  }
}
