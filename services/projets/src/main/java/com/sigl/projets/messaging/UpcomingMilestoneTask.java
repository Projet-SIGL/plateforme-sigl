package com.sigl.projets.messaging;

import com.sigl.projets.application.UpcomingMilestoneService;
import java.time.Clock;
import java.time.LocalDate;
import java.time.ZoneId;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.scheduling.annotation.Scheduled;
import org.springframework.stereotype.Component;

/** Daily run of {@link UpcomingMilestoneService}. */
@Component
class UpcomingMilestoneTask {

  private static final Logger log = LoggerFactory.getLogger(UpcomingMilestoneTask.class);

  private final UpcomingMilestoneService service;
  private final Clock clock;
  private final ZoneId zone;

  UpcomingMilestoneTask(
      UpcomingMilestoneService service,
      Clock clock,
      @Value("${sigl.upcoming-milestones.zone}") ZoneId zone) {
    this.service = service;
    this.clock = clock;
    this.zone = zone;
  }

  @Scheduled(cron = "${sigl.upcoming-milestones.cron}", zone = "${sigl.upcoming-milestones.zone}")
  void run() {
    int count = service.announce(LocalDate.ofInstant(clock.instant(), zone));
    log.info("Announced {} upcoming milestone(s)", count);
  }
}
