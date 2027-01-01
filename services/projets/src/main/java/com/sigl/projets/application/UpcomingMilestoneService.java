package com.sigl.projets.application;

import com.sigl.projets.domain.ProjectStatus;
import com.sigl.projets.infrastructure.MilestoneRepository;
import java.time.LocalDate;
import java.util.EnumSet;
import java.util.List;
import java.util.Set;
import org.springframework.stereotype.Service;

/**
 * A05: announces every day the milestones due in the next 7 days. The Notifications service decides
 * on which of these days the reminder is sent, from the lead time set by the administrator.
 */
@Service
public class UpcomingMilestoneService {

  static final int WINDOW_DAYS = 7;

  /** Nobody works on these projects, so their milestones call for no reminder. */
  static final Set<ProjectStatus> IGNORED_STATUSES =
      EnumSet.of(ProjectStatus.SUSPENDED, ProjectStatus.CLOSED, ProjectStatus.ARCHIVED);

  private final MilestoneRepository milestones;
  private final UpcomingMilestonePublisher publisher;

  public UpcomingMilestoneService(
      MilestoneRepository milestones, UpcomingMilestonePublisher publisher) {
    this.milestones = milestones;
    this.publisher = publisher;
  }

  /** Returns the number of milestones announced. */
  public int announce(LocalDate today) {
    List<UpcomingMilestone> upcoming =
        milestones.findUpcoming(today.plusDays(1), today.plusDays(WINDOW_DAYS), IGNORED_STATUSES);
    upcoming.forEach(milestone -> publisher.publish(milestone, today));
    return upcoming.size();
  }
}
