package com.sigl.notifications.application;

import com.sigl.notifications.domain.NotificationCategory;
import java.time.Instant;
import java.time.ZoneId;
import java.time.format.DateTimeFormatter;
import java.util.Collection;
import java.util.Locale;
import java.util.UUID;
import org.springframework.stereotype.Service;

/** Tells the participants of a meeting that it has been scheduled. */
@Service
public class MeetingNotificationService {

  /** Event names stay in French (glossary, "Événement métier"). */
  public static final String MEETING_SCHEDULED_EVENT_TYPE = "RéunionPlanifiée";

  /** Events carry UTC instants; the company and its users are in France. */
  private static final DateTimeFormatter START_FORMAT =
      DateTimeFormatter.ofPattern("d MMMM yyyy 'à' HH:mm", Locale.FRENCH)
          .withZone(ZoneId.of("Europe/Paris"));

  private final NotificationDispatcher dispatcher;

  MeetingNotificationService(NotificationDispatcher dispatcher) {
    this.dispatcher = dispatcher;
  }

  public void notifyMeetingScheduled(
      String eventId, UUID projectId, Collection<UUID> participantIds, Instant startAt) {
    dispatcher.dispatch(
        new NotificationRequest(
            NotificationCategory.MEETING,
            eventId,
            MEETING_SCHEDULED_EVENT_TYPE,
            participantIds,
            "Vous participez à une réunion le " + START_FORMAT.format(startAt) + ".",
            "/projets/" + projectId + "/reunions"));
  }
}
