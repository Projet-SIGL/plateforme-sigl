package com.sigl.notifications.application;

import java.time.Clock;
import java.time.LocalDate;
import org.springframework.context.annotation.Configuration;
import org.springframework.scheduling.annotation.EnableScheduling;
import org.springframework.scheduling.annotation.Scheduled;
import org.springframework.stereotype.Component;

/** Daily run of the reminders that no event triggers: meetings of tomorrow and appraisals to write. */
@Component
class ReminderTask {

  @Configuration
  @EnableScheduling
  static class SchedulingConfig {}

  private final ReminderService reminders;
  private final Clock clock;

  ReminderTask(ReminderService reminders, Clock clock) {
    this.reminders = reminders;
    this.clock = clock;
  }

  @Scheduled(cron = "${sigl.reminders.cron}", zone = "Europe/Paris")
  void run() {
    LocalDate today = LocalDate.ofInstant(clock.instant(), ReminderService.ZONE);
    reminders.remindMeetingsOfTomorrow(today);
    reminders.remindAppraisals(today);
  }
}
