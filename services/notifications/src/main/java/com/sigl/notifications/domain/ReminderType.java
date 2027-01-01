package com.sigl.notifications.domain;

/** Automatic reminders an administrator can switch on (story A05), with their allowed lead time in days. */
public enum ReminderType {
  /** JalonProche is only published during the last 7 days before the due date. */
  MILESTONE_DUE(1, 7, 3),
  /** Always sent the day before the meeting. */
  MEETING_TOMORROW(1, 1, 1),
  APPRAISAL_DUE(1, 30, 7);

  private final int minLeadDays;
  private final int maxLeadDays;
  private final int defaultLeadDays;

  ReminderType(int minLeadDays, int maxLeadDays, int defaultLeadDays) {
    this.minLeadDays = minLeadDays;
    this.maxLeadDays = maxLeadDays;
    this.defaultLeadDays = defaultLeadDays;
  }

  public int getMinLeadDays() {
    return minLeadDays;
  }

  public int getMaxLeadDays() {
    return maxLeadDays;
  }

  public int getDefaultLeadDays() {
    return defaultLeadDays;
  }
}
