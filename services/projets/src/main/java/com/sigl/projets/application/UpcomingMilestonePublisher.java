package com.sigl.projets.application;

import java.time.LocalDate;

/** Tells the other services that a milestone is due soon. */
public interface UpcomingMilestonePublisher {

  void publish(UpcomingMilestone milestone, LocalDate today);
}
