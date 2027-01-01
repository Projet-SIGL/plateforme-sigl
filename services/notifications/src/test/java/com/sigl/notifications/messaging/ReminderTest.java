package com.sigl.notifications.messaging;

import static org.assertj.core.api.Assertions.assertThat;
import static org.mockito.Mockito.doReturn;
import static org.mockito.Mockito.doThrow;

import com.sigl.notifications.BrokerAndDatabaseTest;
import com.sigl.notifications.application.ApprenticeMasterDirectory;
import com.sigl.notifications.application.ReminderService;
import com.sigl.notifications.domain.ChannelChoice;
import com.sigl.notifications.domain.Notification;
import com.sigl.notifications.domain.NotificationCategory;
import com.sigl.notifications.domain.NotificationPreferences;
import com.sigl.notifications.domain.ReminderSetting;
import com.sigl.notifications.domain.ReminderType;
import com.sigl.notifications.domain.ScheduledMeeting;
import com.sigl.notifications.domain.ValidatedAssignment;
import com.sigl.notifications.infrastructure.NotificationPreferencesRepository;
import com.sigl.notifications.infrastructure.NotificationRepository;
import com.sigl.notifications.infrastructure.ReminderSettingRepository;
import com.sigl.notifications.infrastructure.ScheduledMeetingRepository;
import com.sigl.notifications.infrastructure.ValidatedAssignmentRepository;
import java.time.Instant;
import java.time.LocalDate;
import java.util.List;
import java.util.Map;
import java.util.UUID;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.springframework.amqp.core.AmqpAdmin;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.test.context.bean.override.mockito.MockitoBean;

/** A05 acceptance criteria, from the broker and the daily task to MongoDB. Apprentis is a mock. */
class ReminderTest extends BrokerAndDatabaseTest {

  private static final LocalDate TODAY = LocalDate.of(2027, 2, 1);

  @MockitoBean private ApprenticeMasterDirectory masters;
  @Autowired private ReminderService reminders;
  @Autowired private ReminderSettingRepository settings;
  @Autowired private NotificationRepository notifications;
  @Autowired private NotificationPreferencesRepository preferences;
  @Autowired private ScheduledMeetingRepository meetings;
  @Autowired private ValidatedAssignmentRepository assignments;
  @Autowired private AmqpAdmin amqpAdmin;

  private final UUID manager = UUID.randomUUID();
  private final UUID master = UUID.randomUUID();
  private final UUID apprentice = UUID.randomUUID();
  private final UUID project = UUID.randomUUID();

  @BeforeEach
  void setUp() {
    notifications.deleteAll();
    preferences.deleteAll();
    settings.deleteAll();
    meetings.deleteAll();
    assignments.deleteAll();
    amqpAdmin.purgeQueue("notifications.dlq", false);
    doReturn(master).when(masters).masterUserIdOf(apprentice);
  }

  @Test
  void remindsTheProjectManagerOnTheDayMatchingTheLeadTime() throws InterruptedException {
    switchOn(ReminderType.MILESTONE_DUE, 3);
    UUID tooEarly = UUID.randomUUID();
    UUID due = UUID.randomUUID();
    publishMilestone(tooEarly, TODAY.plusDays(4));
    publishMilestone(due, TODAY.plusDays(3));

    waitUntil(() -> notifications.count() == 1);
    Notification reminder = notifications.findAll().getFirst();
    assertThat(reminder.getRecipientId()).isEqualTo(manager);
    assertThat(reminder.getEventId()).isEqualTo("rappel-jalon:" + due + ":2027-02-04");
    assertThat(reminder.getMessage()).contains("4 février 2027");
    assertThat(reminder.getLink()).isEqualTo("/projets/" + project);
  }

  @Test
  void remindsOfAMilestoneOnceEvenIfTheLeadTimeChanges() throws InterruptedException {
    switchOn(ReminderType.MILESTONE_DUE, 3);
    UUID milestone = UUID.randomUUID();
    LocalDate dueDate = TODAY.plusDays(3);
    publishMilestone(milestone, dueDate);
    publishMilestone(milestone, dueDate);
    waitUntil(() -> notifications.count() == 1);

    switchOn(ReminderType.MILESTONE_DUE, 2);
    reminders.remindMilestone(
        milestone, project, manager, dueDate, Instant.parse("2027-02-02T05:00:00Z"));

    assertThat(notifications.count()).isEqualTo(1);
  }

  @Test
  void remindsTheParticipantsOfAMeetingTheDayBefore() {
    switchOn(ReminderType.MEETING_TOMORROW, 1);
    remember("today", "2027-02-01T22:59:00Z");
    // 23:00 UTC is already midnight in Paris.
    remember("first-minute-of-tomorrow", "2027-02-01T23:00:00Z");
    remember("last-minute-of-tomorrow", "2027-02-02T22:59:00Z");
    remember("day-after", "2027-02-02T23:00:00Z");

    reminders.remindMeetingsOfTomorrow(TODAY);
    reminders.remindMeetingsOfTomorrow(TODAY);

    assertThat(notifications.findByRecipientId(manager))
        .extracting(Notification::getEventId)
        .containsExactlyInAnyOrder(
            "rappel-reunion:first-minute-of-tomorrow:2027-02-01T23:00:00Z",
            "rappel-reunion:last-minute-of-tomorrow:2027-02-02T22:59:00Z");
    assertThat(notifications.findByRecipientId(master)).hasSize(2);
  }

  @Test
  void storesAScheduledMeetingReceivedFromTheBroker() throws InterruptedException {
    publish(
        "reunion.planifiee",
        envelope(
            "RéunionPlanifiée",
            """
            {"reunionId":"RE01","projetId":"%s","participants":["%s"],
             "debut":"2027-02-02T09:00:00Z","fin":"2027-02-02T10:00:00Z"}
            """
                .formatted(project, manager)));

    waitUntil(() -> meetings.existsById("RE01"));
    assertThat(meetings.findById("RE01").orElseThrow().getParticipantIds()).containsExactly(manager);
  }

  @Test
  void remindsTheProjectManagerAndTheMasterOfTheAppraisal() throws InterruptedException {
    switchOn(ReminderType.APPRAISAL_DUE, 7);
    publishDecision("VALIDATED", TODAY.plusDays(7));
    waitUntil(() -> assignments.count() == 1);

    reminders.remindAppraisals(TODAY.minusDays(1));
    assertThat(notifications.count()).isZero();

    reminders.remindAppraisals(TODAY);
    reminders.remindAppraisals(TODAY.plusDays(1));

    assertThat(notifications.findAll())
        .extracting(Notification::getRecipientId)
        .containsExactlyInAnyOrder(manager, master);
  }

  @Test
  void neverRemindsOfARejectedAssignment() throws InterruptedException {
    publishDecision("REJECTED", TODAY.plusDays(7));
    publishDecision("VALIDATED", TODAY.plusDays(8));

    // The second event is consumed after the first, so the count is final once it is stored.
    waitUntil(() -> assignments.count() > 0);
    assertThat(assignments.findAll())
        .extracting(ValidatedAssignment::getEndDate)
        .containsExactly(TODAY.plusDays(8));
  }

  @Test
  void remindsTheMasterLaterWhenApprentisIsUnavailable() {
    switchOn(ReminderType.APPRAISAL_DUE, 7);
    assignments.save(
        new ValidatedAssignment(UUID.randomUUID(), manager, apprentice, TODAY.plusDays(7)));
    doThrow(new IllegalStateException("unavailable")).when(masters).masterUserIdOf(apprentice);

    reminders.remindAppraisals(TODAY);
    assertThat(notifications.findAll())
        .extracting(Notification::getRecipientId)
        .containsExactly(manager);

    doReturn(master).when(masters).masterUserIdOf(apprentice);
    reminders.remindAppraisals(TODAY);
    assertThat(notifications.findAll())
        .extracting(Notification::getRecipientId)
        .containsExactlyInAnyOrder(manager, master);
  }

  @Test
  void sendsNothingWhileTheRemindersAreOff() {
    remember("tomorrow", "2027-02-02T09:00:00Z");
    assignments.save(new ValidatedAssignment(UUID.randomUUID(), manager, apprentice, TODAY));

    reminders.remindMeetingsOfTomorrow(TODAY);
    reminders.remindAppraisals(TODAY);
    reminders.remindMilestone(
        UUID.randomUUID(), project, manager, TODAY.plusDays(3), Instant.parse("2027-02-01T05:00:00Z"));

    assertThat(notifications.count()).isZero();
  }

  @Test
  void followsThePreferencesOfTheRecipient() {
    switchOn(ReminderType.MEETING_TOMORROW, 1);
    preferences.save(
        new NotificationPreferences(
            manager, Map.of(NotificationCategory.MEETING, new ChannelChoice(false, false))));
    remember("tomorrow", "2027-02-02T09:00:00Z");

    reminders.remindMeetingsOfTomorrow(TODAY);

    assertThat(notifications.findByRecipientId(manager)).isEmpty();
    assertThat(notifications.findByRecipientId(master)).hasSize(1);
  }

  @Test
  void sendsIncompleteEventsToTheDeadLetterQueue() {
    publish("jalon.proche", envelope("JalonProche", "{\"jalonId\":\"" + UUID.randomUUID() + "\"}"));
    assertThat(rabbit.receive("notifications.dlq", TIMEOUT.toMillis())).isNotNull();

    publish("affectation.decidee", envelope("AffectationDécidée", "{\"decision\":\"VALIDATED\"}"));
    assertThat(rabbit.receive("notifications.dlq", TIMEOUT.toMillis())).isNotNull();
  }

  private void switchOn(ReminderType type, int leadDays) {
    settings.save(new ReminderSetting(type, true, leadDays));
  }

  private void remember(String meetingId, String startAt) {
    reminders.rememberMeeting(
        new ScheduledMeeting(meetingId, project, List.of(manager, master), Instant.parse(startAt)));
  }

  private void publishMilestone(UUID milestone, LocalDate dueDate) {
    publish(
        "jalon.proche",
        envelope(
            "JalonProche",
            """
            {"jalonId":"%s","projetId":"%s","chefProjetId":"%s","echeance":"%s"}
            """
                .formatted(milestone, project, manager, dueDate)));
  }

  private void publishDecision(String decision, LocalDate endDate) {
    publish(
        "affectation.decidee",
        envelope(
            "AffectationDécidée",
            """
            {"affectationId":"%s","projetId":"%s","chefProjetId":"%s","apprentiId":"%s",
             "decision":"%s","deciderId":"%s","dateDebut":"2027-01-04","dateFin":"%s"}
            """
                .formatted(
                    UUID.randomUUID(), project, manager, apprentice, decision, master, endDate)));
  }

  private static String envelope(String eventType, String data) {
    return """
        {"eventId":"%s","eventType":"%s","schemaVersion":1,"occurredAt":"2027-02-01T05:00:00Z",
         "producer":"test","correlationId":"c-1","data":%s}
        """
        .formatted(UUID.randomUUID(), eventType, data);
  }
}
