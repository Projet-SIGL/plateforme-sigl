package com.sigl.notifications.application;

import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.verify;

import java.time.Clock;
import java.time.Instant;
import java.time.LocalDate;
import java.time.ZoneOffset;
import org.junit.jupiter.api.Test;

class ReminderTaskTest {

  @Test
  void usesTheDateInParisEvenWhenItIsStillTheDayBeforeInUtc() {
    ReminderService reminders = mock(ReminderService.class);
    Clock lateEveningUtc = Clock.fixed(Instant.parse("2027-02-01T23:30:00Z"), ZoneOffset.UTC);

    new ReminderTask(reminders, lateEveningUtc).run();

    verify(reminders).remindMeetingsOfTomorrow(LocalDate.of(2027, 2, 2));
    verify(reminders).remindAppraisals(LocalDate.of(2027, 2, 2));
  }
}
