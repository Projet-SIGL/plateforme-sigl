package com.sigl.notifications.domain;

import org.springframework.data.annotation.Id;
import org.springframework.data.mongodb.core.mapping.Document;

/** Whether one kind of reminder is sent, and how many days ahead. One document per reminder type. */
@Document("reminder_settings")
public class ReminderSetting {

  @Id private ReminderType type;
  private boolean enabled;
  private int leadDays;

  protected ReminderSetting() {}

  public ReminderSetting(ReminderType type, boolean enabled, int leadDays) {
    if (type == null) {
      throw new InvalidRequestException("A reminder setting needs a type");
    }
    if (leadDays < type.getMinLeadDays() || leadDays > type.getMaxLeadDays()) {
      throw new InvalidRequestException(
          "The lead time of %s must be between %d and %d days"
              .formatted(type, type.getMinLeadDays(), type.getMaxLeadDays()));
    }
    this.type = type;
    this.enabled = enabled;
    this.leadDays = leadDays;
  }

  /** Reminders stay off until an administrator switches them on. */
  public static ReminderSetting defaultOf(ReminderType type) {
    return new ReminderSetting(type, false, type.getDefaultLeadDays());
  }

  public ReminderType getType() {
    return type;
  }

  public boolean isEnabled() {
    return enabled;
  }

  public int getLeadDays() {
    return leadDays;
  }
}
