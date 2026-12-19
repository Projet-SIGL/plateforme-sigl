package com.sigl.projets.application;

import com.sigl.projets.application.ProjectService.ProjectFilter;
import com.sigl.projets.application.ProjectService.Viewer;
import com.sigl.projets.domain.Assignment;
import com.sigl.projets.domain.AssignmentRates;
import com.sigl.projets.domain.AssignmentStatus;
import com.sigl.projets.domain.InvalidRequestException;
import com.sigl.projets.domain.Milestone;
import com.sigl.projets.domain.Project;
import com.sigl.projets.infrastructure.AssignmentRepository;
import com.sigl.projets.infrastructure.MilestoneRepository;
import java.time.LocalDate;
import java.time.temporal.ChronoUnit;
import java.util.ArrayList;
import java.util.EnumSet;
import java.util.HashMap;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.UUID;
import java.util.stream.Collectors;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

/**
 * Story R07: for each apprentice assigned during a period, their projects, rates, total rate (R1)
 * and alerts: a full load, or a milestone of one of their projects during school or exams (R5).
 */
@Service
public class AssignmentDashboardService {

  /** Longest period the dashboard computes at once (one school year and a bit). */
  static final long MAX_PERIOD_DAYS = 400;

  public enum AlertReason {
    /** The apprentice's assignments reach 100 % on at least one day of the period. */
    FULL_LOAD,
    /** A milestone of one of their projects falls in a CLASS or EXAM period (R5). */
    SCHEDULE_CONFLICT
  }

  public record Alert(AlertReason reason, UUID projectId, LocalDate date, String calendarEventType) {}

  /** One assignment; projectName is null when rule R8 hides the project from the viewer. */
  public record Line(
      UUID assignmentId,
      UUID projectId,
      String projectName,
      String role,
      int assignmentRate,
      AssignmentStatus status,
      LocalDate startDate,
      LocalDate endDate) {}

  public record ApprenticeLoad(UUID apprenticeId, List<Line> assignments, int totalRate, List<Alert> alerts) {}

  private final AssignmentRepository assignments;
  private final MilestoneRepository milestones;
  private final ProjectService projects;
  private final ScheduleConflictDetector conflicts;

  public AssignmentDashboardService(
      AssignmentRepository assignments,
      MilestoneRepository milestones,
      ProjectService projects,
      ScheduleConflictDetector conflicts) {
    this.assignments = assignments;
    this.milestones = milestones;
    this.projects = projects;
    this.conflicts = conflicts;
  }

  @Transactional(readOnly = true)
  public List<ApprenticeLoad> dashboard(Viewer viewer, LocalDate from, LocalDate to) {
    if (from == null || to == null) {
      throw new InvalidRequestException("debut and fin are required");
    }
    if (from.isAfter(to)) {
      throw new InvalidRequestException("debut must not be after fin");
    }
    if (ChronoUnit.DAYS.between(from, to) > MAX_PERIOD_DAYS) {
      throw new InvalidRequestException("The period is limited to " + MAX_PERIOD_DAYS + " days");
    }
    List<Assignment> found =
        assignments.findAllOverlapping(
            EnumSet.of(AssignmentStatus.PROPOSED, AssignmentStatus.VALIDATED), from, to);
    // R8: the load counts every assignment, but a hidden project is not named.
    Map<UUID, String> visibleNames =
        projects.search(viewer, new ProjectFilter(null, null, null)).stream()
            .collect(Collectors.toMap(Project::getId, Project::getName));
    Map<UUID, List<Milestone>> milestonesByProject = new HashMap<>();

    Map<UUID, List<Assignment>> byApprentice =
        found.stream()
            .collect(Collectors.groupingBy(Assignment::getApprenticeId, LinkedHashMap::new, Collectors.toList()));
    List<ApprenticeLoad> loads = new ArrayList<>();
    byApprentice.forEach(
        (apprenticeId, own) -> {
          int total = AssignmentRates.peakRate(own, from, to);
          List<Alert> alerts = new ArrayList<>();
          if (total >= AssignmentRates.MAX_TOTAL_RATE) {
            alerts.add(new Alert(AlertReason.FULL_LOAD, null, null, null));
          }
          for (Assignment assignment : own) {
            List<Milestone> projectMilestones =
                milestonesByProject.computeIfAbsent(
                    assignment.getProjectId(), milestones::findByProjectIdOrderByDueDate);
            alerts.addAll(scheduleConflicts(assignment, projectMilestones, from, to));
          }
          List<Line> lines =
              own.stream()
                  .map(
                      a ->
                          new Line(
                              a.getId(),
                              a.getProjectId(),
                              visibleNames.get(a.getProjectId()),
                              a.getRole(),
                              a.getAssignmentRate(),
                              a.getStatus(),
                              a.getStartDate(),
                              a.getEndDate()))
                  .toList();
          loads.add(new ApprenticeLoad(apprenticeId, lines, total, alerts));
        });
    return loads;
  }

  /** Milestones of the project due while the apprentice works on it, within the period. */
  private List<Alert> scheduleConflicts(
      Assignment assignment, List<Milestone> projectMilestones, LocalDate from, LocalDate to) {
    LocalDate first = later(assignment.getStartDate(), from);
    LocalDate last = earlier(assignment.getEndDate(), to);
    return projectMilestones.stream()
        .map(Milestone::getDueDate)
        .filter(date -> !date.isBefore(first) && !date.isAfter(last))
        .distinct()
        .flatMap(date -> conflicts.conflictsOn(assignment.getProjectId(), date).stream())
        .filter(conflict -> conflict.apprenticeId().equals(assignment.getApprenticeId()))
        .map(
            conflict ->
                new Alert(
                    AlertReason.SCHEDULE_CONFLICT,
                    assignment.getProjectId(),
                    conflict.date(),
                    conflict.calendarEventType()))
        .toList();
  }

  private static LocalDate later(LocalDate a, LocalDate b) {
    return a.isAfter(b) ? a : b;
  }

  private static LocalDate earlier(LocalDate a, LocalDate b) {
    return a.isBefore(b) ? a : b;
  }
}
