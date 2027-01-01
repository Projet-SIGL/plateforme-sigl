package com.sigl.notifications.domain;

import java.util.EnumMap;
import java.util.Map;
import java.util.UUID;
import org.springframework.data.annotation.Id;
import org.springframework.data.mongodb.core.mapping.Document;

/** Channels chosen by one user, keyed by their Keycloak id. */
@Document("notification_preferences")
public class NotificationPreferences {

  @Id private UUID userId;
  private Map<NotificationCategory, ChannelChoice> choices;

  protected NotificationPreferences() {}

  public NotificationPreferences(UUID userId, Map<NotificationCategory, ChannelChoice> choices) {
    this.userId = userId;
    this.choices = Map.copyOf(choices);
  }

  public static NotificationPreferences defaultsFor(UUID userId) {
    return new NotificationPreferences(userId, Map.of());
  }

  public UUID getUserId() {
    return userId;
  }

  /** A category added after the user saved their preferences falls back to the default. */
  public ChannelChoice choiceFor(NotificationCategory category) {
    return choices.getOrDefault(category, ChannelChoice.DEFAULT);
  }

  public Map<NotificationCategory, ChannelChoice> allChoices() {
    Map<NotificationCategory, ChannelChoice> all = new EnumMap<>(NotificationCategory.class);
    for (NotificationCategory category : NotificationCategory.values()) {
      all.put(category, choiceFor(category));
    }
    return all;
  }
}
