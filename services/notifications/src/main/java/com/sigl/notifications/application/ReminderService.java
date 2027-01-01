package com.sigl.notifications.application;

import com.sigl.notifications.domain.NotificationCategory;
import com.sigl.notifications.domain.ReminderSetting;
import com.sigl.notifications.domain.ReminderType;
import com.sigl.notifications.domain.ScheduledMeeting;
import com.sigl.notifications.domain.ValidatedAssignment;
import com.sigl.notifications.infrastructure.ScheduledMeetingRepository;
import com.sigl.notifications.infrastructure.ValidatedAssignmentRepository;
import java.time.Instant;
import java.time.LocalDate;
import java.time.ZoneId;
import java.time.format.DateTimeFormatter;
import java.time.temporal.ChronoUnit;
import java.util.List;
import java.util.Locale;
import java.util.Optional;
import java.util.UUID;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.stereotype.Service;

/**
 * A05: sends the reminders the administrator switched on. Each reminder has its own deduplication
 * key, built from its subject rather than from the broker event, so that running again, a
 * redelivered event or a new lead time never sends it twice (RT-16).
 */
@Service
public class ReminderService {

  static final ZoneId ZONE = ZoneId.of("Europe/Paris");

  private static final Logger log = LoggerFactory.getLogger(ReminderService.class);
  private static final DateTimeFormatter DATE =
      DateTimeFormatter.ofPattern("d MMMM yyyy", Locale.FRENCH);
  private static final DateTimeFormatter DATE_TIME =
      DateTimeFormatter.ofPattern("d MMMM yyyy 'à' HH:mm", Locale.FRENCH).withZone(ZONE);

  private final ReminderSettingService settings;
  private final ScheduledMeetingRepository meetings;
  private final ValidatedAssignmentRepository assignments;
  private final ApprenticeMasterDirectory masters;
  private final NotificationDispatcher dispatcher;

  ReminderService(
      ReminderSettingService settings,
      ScheduledMeetingRepository meetings,
      ValidatedAssignmentRepository assignments,
      ApprenticeMasterDirectory masters,
      NotificationDispatcher dispatcher) {
    this.settings = settings;
    this.meetings = meetings;
    this.assignments = assignments;
    this.masters = masters;
    this.dispatcher = dispatcher;
  }

  /** Kept even while the reminder is off: it may be switched on before the meeting. */
  public void rememberMeeting(ScheduledMeeting meeting) {
    meetings.save(meeting);
  }

  /** Kept even while the reminder is off: it may be switched on before the end date. */
  public void rememberAssignment(ValidatedAssignment assignment) {
    assignments.save(assignment);
  }

  /**
   * The Projets service announces a milestone on each of its last 7 days; the reminder goes out on
   * the one matching the lead time. Days are counted from the announcement, not from now, so that a
   * late delivery does not lose the reminder.
   */
  public void remindMilestone(
      UUID milestoneId, UUID projectId, UUID projectManagerId, LocalDate dueDate, Instant announcedAt) {
    ReminderSetting setting = settings.find(ReminderType.MILESTONE_DUE);
    long daysLeft = ChronoUnit.DAYS.between(LocalDate.ofInstant(announcedAt, ZONE), dueDate);
    if (!setting.isEnabled() || daysLeft != setting.getLeadDays()) {
      return;
    }
    dispatcher.dispatch(
        new NotificationRequest(
            NotificationCategory.MILESTONE,
            "rappel-jalon:" + milestoneId + ":" + dueDate,
            "JalonProche",
            List.of(projectManagerId),
            "Rappel : un jalon de votre projet arrive à échéance le " + DATE.format(dueDate) + ".",
            "/projets/" + projectId));
  }

  public void remindMeetingsOfTomorrow(LocalDate today) {
    if (!settings.find(ReminderType.MEETING_TOMORROW).isEnabled()) {
      return;
    }
    Instant from = today.plusDays(1).atStartOfDay(ZONE).toInstant();
    Instant to = today.plusDays(2).atStartOfDay(ZONE).toInstant();
    for (ScheduledMeeting meeting : meetings.findStartingBetween(from, to)) {
      sendSafely(
          new NotificationRequest(
              NotificationCategory.MEETING,
              "rappel-reunion:" + meeting.getMeetingId() + ":" + meeting.getStartAt(),
              "RappelRéunion",
              meeting.getParticipantIds(),
              "Rappel : vous avez une réunion demain, le "
                  + DATE_TIME.format(meeting.getStartAt())
                  + ".",
              "/projets/" + meeting.getProjectId() + "/reunions"));
    }
  }

  /** Looks at the whole period until the lead time, so a day without a run is caught up. */
  public void remindAppraisals(LocalDate today) {
    ReminderSetting setting = settings.find(ReminderType.APPRAISAL_DUE);
    if (!setting.isEnabled()) {
      return;
    }
    for (ValidatedAssignment assignment :
        assignments.findEndingBetween(today, today.plusDays(setting.getLeadDays()))) {
      sendSafely(appraisalReminder(assignment, assignment.getProjectManagerId()));
      findMaster(assignment)
          .ifPresent(master -> sendSafely(appraisalReminder(assignment, master)));
    }
  }

  private static NotificationRequest appraisalReminder(
      ValidatedAssignment assignment, UUID recipientId) {
    return new NotificationRequest(
        NotificationCategory.APPRAISAL,
        "rappel-appreciation:" + assignment.getAssignmentId(),
        "RappelAppréciation",
        List.of(recipientId),
        "Rappel : l'affectation d'un apprenti se termine le "
            + DATE.format(assignment.getEndDate())
            + ". Pensez à rédiger son appréciation.",
        "/apprentis/" + assignment.getApprenticeId() + "/evaluations");
  }

  /** Without an answer from Apprentis, the project manager is still reminded and the next run retries. */
  private Optional<UUID> findMaster(ValidatedAssignment assignment) {
    try {
      return Optional.of(masters.masterUserIdOf(assignment.getApprenticeId()));
    } catch (RuntimeException e) {
      log.warn("Master not found for assignment {}", assignment.getAssignmentId(), e);
      return Optional.empty();
    }
  }

  /** One failed reminder must not stop the others; the next run sends it again. */
  private void sendSafely(NotificationRequest reminder) {
    try {
      dispatcher.dispatch(reminder);
    } catch (RuntimeException e) {
      log.error("Reminder {} could not be sent", reminder.eventId(), e);
    }
  }
}
