package com.sigl.notifications.domain;

/**
 * Kinds of events a user can configure (U04). Several broker events may share one category, e.g.
 * ApprentiAffecté and AffectationDécidée both belong to {@link #ASSIGNMENT}.
 */
public enum NotificationCategory {
  ASSIGNMENT,
  MEETING,
  MILESTONE,
  DOCUMENT,
  APPRAISAL
}
