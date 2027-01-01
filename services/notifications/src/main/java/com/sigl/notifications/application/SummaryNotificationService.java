package com.sigl.notifications.application;

import com.sigl.notifications.domain.ChannelChoice;
import com.sigl.notifications.domain.Notification;
import java.time.Clock;
import java.time.Instant;
import java.util.UUID;
import org.springframework.stereotype.Service;

/** E04: tells the contacts of the apprentice's school that an appraisal summary was sent to them. */
@Service
public class SummaryNotificationService {

  /** Event names stay in French (glossary, "Événement métier"). */
  public static final String SUMMARY_SENT_EVENT_TYPE = "FicheSyntheseTransmise";

  static final String SUMMARY_SENT_MESSAGE =
      "Une nouvelle fiche de synthèse est disponible pour un apprenti que vous suivez.";

  private final SchoolContactDirectory schoolContacts;
  private final NotificationStore notifications;
  private final Clock clock;

  SummaryNotificationService(
      SchoolContactDirectory schoolContacts, NotificationStore notifications, Clock clock) {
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
      notifications.saveOnce(
          new Notification(
              contactUserId,
              eventId,
              SUMMARY_SENT_EVENT_TYPE,
              SUMMARY_SENT_MESSAGE,
              link,
              now,
              ChannelChoice.PLATFORM_ONLY));
    }
  }
}
