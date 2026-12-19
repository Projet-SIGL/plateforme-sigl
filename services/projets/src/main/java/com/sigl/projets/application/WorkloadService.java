package com.sigl.projets.application;

import com.sigl.projets.application.ProjectService.ProjectFilter;
import com.sigl.projets.application.ProjectService.Viewer;
import com.sigl.projets.domain.Assignment;
import com.sigl.projets.domain.AssignmentRates;
import com.sigl.projets.domain.AssignmentStatus;
import com.sigl.projets.domain.InvalidRequestException;
import com.sigl.projets.domain.Project;
import com.sigl.projets.domain.Team;
import com.sigl.projets.infrastructure.AssignmentRepository;
import com.sigl.projets.infrastructure.TeamRepository;
import java.time.LocalDate;
import java.time.temporal.ChronoUnit;
import java.util.ArrayList;
import java.util.Collection;
import java.util.EnumSet;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.UUID;
import java.util.function.Function;
import java.util.stream.Collectors;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

/**
 * Story L05: workload of the apprentices and of the project teams over a period, computed from
 * assignments (rate and dates, rule R1), not from tasks.
 */
@Service
public class WorkloadService {

  static final long MAX_PERIOD_DAYS = 400;

  /** Total rate of one person: the peak of their proposed and validated assignments over the period. */
  public record PersonLoad(UUID userId, int totalRate, boolean overloaded) {}

  public record TeamLoad(
      UUID teamId, String teamName, UUID projectId, String projectName, List<PersonLoad> members, boolean overloaded) {}

  public record Workload(List<PersonLoad> apprentices, List<TeamLoad> teams) {}

  private final AssignmentRepository assignments;
  private final TeamRepository teams;
  private final ProjectService projects;

  public WorkloadService(AssignmentRepository assignments, TeamRepository teams, ProjectService projects) {
    this.assignments = assignments;
    this.teams = teams;
    this.projects = projects;
  }

  @Transactional(readOnly = true)
  public Workload workload(Viewer viewer, LocalDate from, LocalDate to) {
    if (from == null || to == null) {
      throw new InvalidRequestException("debut and fin are required");
    }
    if (from.isAfter(to)) {
      throw new InvalidRequestException("debut must not be after fin");
    }
    if (ChronoUnit.DAYS.between(from, to) > MAX_PERIOD_DAYS) {
      throw new InvalidRequestException("The period is limited to " + MAX_PERIOD_DAYS + " days");
    }
    Map<UUID, List<Assignment>> byPerson =
        assignments
            .findAllOverlapping(EnumSet.of(AssignmentStatus.PROPOSED, AssignmentStatus.VALIDATED), from, to)
            .stream()
            .collect(Collectors.groupingBy(Assignment::getApprenticeId, LinkedHashMap::new, Collectors.toList()));
    // A person's total counts all their assignments, as in R07; R8 only hides which projects.
    Map<UUID, PersonLoad> loads = new LinkedHashMap<>();
    byPerson.forEach((person, own) -> loads.put(person, load(person, own, from, to)));

    Map<UUID, Project> visible =
        projects.search(viewer, new ProjectFilter(null, null, null)).stream()
            .collect(Collectors.toMap(Project::getId, Function.identity()));
    List<TeamLoad> teamLoads = new ArrayList<>();
    if (!visible.isEmpty()) {
      for (Team team : teams.findByProjectIdInOrderByName(visible.keySet())) {
        List<PersonLoad> members =
            team.getMemberIds().stream()
                .sorted()
                .map(member -> loads.getOrDefault(member, new PersonLoad(member, 0, false)))
                .toList();
        Project project = visible.get(team.getProjectId());
        teamLoads.add(
            new TeamLoad(
                team.getId(),
                team.getName(),
                project.getId(),
                project.getName(),
                members,
                members.stream().anyMatch(PersonLoad::overloaded)));
      }
    }
    return new Workload(List.copyOf(loads.values()), teamLoads);
  }

  private static PersonLoad load(UUID person, Collection<Assignment> own, LocalDate from, LocalDate to) {
    int total = AssignmentRates.peakRate(own, from, to);
    return new PersonLoad(person, total, total > AssignmentRates.MAX_TOTAL_RATE);
  }
}
