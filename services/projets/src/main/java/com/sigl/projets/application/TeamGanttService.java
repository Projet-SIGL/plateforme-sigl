package com.sigl.projets.application;

import com.sigl.projets.domain.Assignment;
import com.sigl.projets.domain.AssignmentRates;
import com.sigl.projets.domain.AssignmentRates.RatePeriod;
import com.sigl.projets.domain.AssignmentStatus;
import com.sigl.projets.domain.ForbiddenActionException;
import com.sigl.projets.domain.InvalidRequestException;
import com.sigl.projets.domain.NotFoundException;
import com.sigl.projets.domain.Project;
import com.sigl.projets.domain.Team;
import com.sigl.projets.infrastructure.AssignmentRepository;
import com.sigl.projets.infrastructure.ProjectRepository;
import com.sigl.projets.infrastructure.TeamRepository;
import java.time.LocalDate;
import java.time.temporal.ChronoUnit;
import java.util.EnumSet;
import java.util.List;
import java.util.Set;
import java.util.TreeSet;
import java.util.UUID;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

/**
 * Story C15: simplified Gantt chart of a project's team for its manager. The load comes from
 * assignments (rate and dates), as in R1 and L05, not from tasks, which have no duration.
 */
@Service
public class TeamGanttService {

  /** Longest period drawn at once: about two years, enough for a whole project. */
  static final long MAX_PERIOD_DAYS = 800;

  private static final Set<AssignmentStatus> COUNTED = EnumSet.of(AssignmentStatus.PROPOSED, AssignmentStatus.VALIDATED);

  /** One bar: an assignment of the member on this project. */
  public record Bar(
      UUID assignmentId, String role, int assignmentRate, AssignmentStatus status, LocalDate startDate, LocalDate endDate) {}

  /**
   * A member of the project's teams or an apprentice assigned to it; overloads are the periods
   * where their assignments on all projects add up to more than 100 %.
   */
  public record MemberRow(UUID userId, List<Bar> assignments, List<RatePeriod> overloads) {}

  public record Gantt(UUID projectId, LocalDate from, LocalDate to, List<MemberRow> members) {}

  private final ProjectRepository projects;
  private final TeamRepository teams;
  private final AssignmentRepository assignments;

  public TeamGanttService(ProjectRepository projects, TeamRepository teams, AssignmentRepository assignments) {
    this.projects = projects;
    this.teams = teams;
    this.assignments = assignments;
  }

  /** {@code from} and {@code to} default to the project's dates. */
  @Transactional(readOnly = true)
  public Gantt gantt(UUID userId, UUID projectId, LocalDate from, LocalDate to) {
    Project project = projects.findById(projectId).orElseThrow(() -> new NotFoundException("Project not found"));
    if (!project.isManagedBy(userId)) {
      throw new ForbiddenActionException("Only the project manager sees the team's Gantt chart");
    }
    LocalDate start = from != null ? from : project.getStartDate();
    LocalDate end = to != null ? to : project.getEndDate();
    if (start == null || end == null) {
      throw new InvalidRequestException("debut and fin are required for a project without dates");
    }
    if (start.isAfter(end)) {
      throw new InvalidRequestException("debut must not be after fin");
    }
    if (ChronoUnit.DAYS.between(start, end) > MAX_PERIOD_DAYS) {
      throw new InvalidRequestException("The period is limited to " + MAX_PERIOD_DAYS + " days");
    }

    List<Assignment> onProject =
        assignments.findByProjectIdOrderByStartDate(projectId).stream()
            .filter(a -> COUNTED.contains(a.getStatus()) && a.overlaps(start, end))
            .toList();
    Set<UUID> members = new TreeSet<>();
    teams.findByProjectIdOrderByName(projectId).stream().map(Team::getMemberIds).forEach(members::addAll);
    onProject.forEach(a -> members.add(a.getApprenticeId()));

    List<MemberRow> rows =
        members.stream()
            .map(
                member -> {
                  List<Bar> bars =
                      onProject.stream()
                          .filter(a -> a.getApprenticeId().equals(member))
                          .map(
                              a ->
                                  new Bar(
                                      a.getId(), a.getRole(), a.getAssignmentRate(), a.getStatus(), a.getStartDate(), a.getEndDate()))
                          .toList();
                  // Only an apprentice with assignments here can be overloaded by them.
                  List<RatePeriod> overloads =
                      bars.isEmpty()
                          ? List.of()
                          : AssignmentRates.overloadedPeriods(
                              assignments.findOverlapping(member, COUNTED, start, end), start, end);
                  return new MemberRow(member, bars, overloads);
                })
            .toList();
    return new Gantt(projectId, start, end, rows);
  }
}
