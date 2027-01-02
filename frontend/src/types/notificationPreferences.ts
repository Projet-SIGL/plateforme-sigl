/** Kinds of events a user can configure (story U04), as named by the Notifications service. */
export type NotificationCategory = 'ASSIGNMENT' | 'MEETING' | 'MILESTONE' | 'DOCUMENT' | 'APPRAISAL';

export interface NotificationPreference {
  category: NotificationCategory;
  inPlatform: boolean;
  email: boolean;
}

/** Body of `GET` and `PUT /api/notifications/preferences`: every category, once. */
export interface NotificationPreferences {
  preferences: NotificationPreference[];
}

export const NOTIFICATION_CATEGORY_LABELS: Record<NotificationCategory, string> = {
  ASSIGNMENT: 'Affectation',
  MEETING: 'Réunion',
  MILESTONE: 'Jalon',
  DOCUMENT: 'Document déposé',
  APPRAISAL: 'Appréciation à rédiger',
};
