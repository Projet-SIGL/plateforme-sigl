package com.sigl.projets.application;

import com.sigl.projets.application.AssignmentDashboardService.Alert;
import com.sigl.projets.application.AssignmentDashboardService.AlertReason;
import com.sigl.projets.application.ProjectService.ProjectFilter;
import com.sigl.projets.application.ProjectService.Viewer;
import com.sigl.projets.domain.Milestone;
import com.sigl.projets.domain.Project;
import com.sigl.projets.domain.ProjectStatus;
import com.sigl.projets.infrastructure.MilestoneRepository;
import java.time.LocalDate;
import java.util.ArrayList;
import java.util.EnumMap;
import java.util.EnumSet;
import java.util.List;
import java.util.Map;
import java.util.Set;
import java.util.UUID;
import java.util.function.Function;
import java.util.stream.Collectors;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

/**
 * Story L04: portfolio dashboard of the management, HR and admins. Only the projects the viewer
 * may see (R8) are counted, listed or named.
 */
@Service
public class PortfolioService {

  /** Period of the alerts when the caller gives none: the next three months. */
  static final long DEFAULT_ALERT_PERIOD_DAYS = 90;

  /** A closed or archived project no longer has milestones to chase. */
  private static final Set<ProjectStatus> FINISHED = EnumSet.of(ProjectStatus.CLOSED, ProjectStatus.ARCHIVED);

  public record LateMilestone(
      UUID milestoneId, UUID projectId, String projectName, String label, LocalDate dueDate) {}

  /** An alert of the assignments dashboard (R07), for one apprentice. */
  public record PortfolioAlert(
      UUID apprenticeId, AlertReason reason, UUID projectId, String projectName, LocalDate date, String calendarEventType) {}

  public record Portfolio(
      Map<ProjectStatus, Long> projectsByStatus,
      List<LateMilestone> lateMilestones,
      List<PortfolioAlert> alerts,
      LocalDate alertsFrom,
      LocalDate alertsTo) {}

  private final ProjectService projects;
  private final MilestoneRepository milestones;
  private final AssignmentDashboardService assignments;

  public PortfolioService(
      ProjectService projects, MilestoneRepository milestones, AssignmentDashboardService assignments) {
    this.projects = projects;
    this.milestones = milestones;
    this.assignments = assignments;
  }

  /**
   * @param today the day milestones are late against, in the company's time zone
   * @param from start of the alerts period, or null for today
   * @param to end of the alerts period, or null for 90 days after {@code from}
   */
  @Transactional(readOnly = true)
  public Portfolio portfolio(Viewer viewer, LocalDate today, LocalDate from, LocalDate to) {
    LocalDate alertsFrom = from != null ? from : today;
    LocalDate alertsTo = to != null ? to : alertsFrom.plusDays(DEFAULT_ALERT_PERIOD_DAYS);

    Map<UUID, Project> visible =
        projects.search(viewer, new ProjectFilter(null, null, null)).stream()
            .collect(Collectors.toMap(Project::getId, Function.identity()));

    Map<ProjectStatus, Long> byStatus = new EnumMap<>(ProjectStatus.class);
    for (ProjectStatus status : ProjectStatus.values()) {
      byStatus.put(status, 0L);
    }
    visible.values().forEach(p -> byStatus.merge(p.getStatus(), 1L, Long::sum));

    List<LateMilestone> late = new ArrayList<>();
    for (Milestone milestone : milestones.findByReachedAtIsNullAndDueDateBeforeOrderByDueDate(today)) {
      Project project = visible.get(milestone.getProjectId());
      if (project != null && !FINISHED.contains(project.getStatus())) {
        late.add(
            new LateMilestone(
                milestone.getId(), project.getId(), project.getName(), milestone.getLabel(), milestone.getDueDate()));
      }
    }

    List<PortfolioAlert> alerts = new ArrayList<>();
    assignments
        .dashboard(viewer, alertsFrom, alertsTo)
        .forEach(
            load -> {
              for (Alert alert : load.alerts()) {
                Project project = alert.projectId() == null ? null : visible.get(alert.projectId());
                // R8: an alert about a hidden project is left out, not just unnamed.
                if (alert.projectId() == null || project != null) {
                  alerts.add(
                      new PortfolioAlert(
                          load.apprenticeId(),
                          alert.reason(),
                          alert.projectId(),
                          project == null ? null : project.getName(),
                          alert.date(),
                          alert.calendarEventType()));
                }
              }
            });

    return new Portfolio(byStatus, late, alerts, alertsFrom, alertsTo);
  }
}
