package com.sigl.notifications.application;

import com.sigl.notifications.domain.Notification;
import com.sigl.notifications.infrastructure.NotificationRepository;
import java.time.Clock;
import java.time.Instant;
import java.util.UUID;
import org.springframework.dao.DuplicateKeyException;
import org.springframework.stereotype.Service;

/** E04: tells the contacts of the apprentice's school that an appraisal summary was sent to them. */
@Service
public class SummaryNotificationService {

  /** Event names stay in French (glossary, "Événement métier"). */
  public static final String SUMMARY_SENT_EVENT_TYPE = "FicheSyntheseTransmise";

  static final String SUMMARY_SENT_MESSAGE =
      "Une nouvelle fiche de synthèse est disponible pour un apprenti que vous suivez.";

  private final SchoolContactDirectory schoolContacts;
  private final NotificationRepository notifications;
  private final Clock clock;

  public SummaryNotificationService(
      SchoolContactDirectory schoolContacts, NotificationRepository notifications, Clock clock) {
    this.schoolContacts = schoolContacts;
    this.notifications = notifications;
    this.clock = clock;
  }

  /**
   * Only the contacts of {@code schoolId}, the school the summary was sent to, are notified. A
   * redelivered event skips the contacts already notified, so a retry after a partial failure
   * completes the remaining ones without duplicating the others.
   */
  public void notifySummarySent(String eventId, UUID apprenticeId, UUID schoolId) {
    String link = "/apprentis/" + apprenticeId + "/evaluations";
    Instant now = clock.instant();
    for (UUID contactUserId : schoolContacts.contactUserIdsOf(schoolId)) {
      if (notifications.existsByEventIdAndRecipientId(eventId, contactUserId)) {
        continue;
      }
      try {
        notifications.save(
            new Notification(
                contactUserId, eventId, SUMMARY_SENT_EVENT_TYPE, SUMMARY_SENT_MESSAGE, link, now));
      } catch (DuplicateKeyException concurrentDelivery) {
        // Another consumer stored the same notification between the check and the insert.
      }
    }
  }
}
