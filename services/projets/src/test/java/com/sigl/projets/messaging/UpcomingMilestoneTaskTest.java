package com.sigl.projets.messaging;

import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.verify;

import com.sigl.projets.application.UpcomingMilestoneService;
import java.time.Clock;
import java.time.Instant;
import java.time.LocalDate;
import java.time.ZoneId;
import java.time.ZoneOffset;
import org.junit.jupiter.api.Test;

class UpcomingMilestoneTaskTest {

  @Test
  void usesTheDateInParisEvenWhenItIsStillTheDayBeforeInUtc() {
    UpcomingMilestoneService service = mock(UpcomingMilestoneService.class);
    Clock lateEveningUtc = Clock.fixed(Instant.parse("2027-02-01T23:30:00Z"), ZoneOffset.UTC);

    new UpcomingMilestoneTask(service, lateEveningUtc, ZoneId.of("Europe/Paris")).run();

    verify(service).announce(LocalDate.of(2027, 2, 2));
  }
}
