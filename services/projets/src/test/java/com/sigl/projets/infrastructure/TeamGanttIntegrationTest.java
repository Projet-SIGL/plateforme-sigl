package com.sigl.projets.infrastructure;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;

import com.sigl.projets.application.TeamGanttService;
import com.sigl.projets.application.TeamGanttService.Bar;
import com.sigl.projets.application.TeamGanttService.Gantt;
import com.sigl.projets.application.TeamGanttService.MemberRow;
import com.sigl.projets.domain.AssignmentRates.RatePeriod;
import com.sigl.projets.domain.ForbiddenActionException;
import com.sigl.projets.domain.InvalidRequestException;
import com.sigl.projets.domain.NotFoundException;
import java.sql.Date;
import java.time.LocalDate;
import java.util.UUID;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.context.annotation.Import;

/** Story C15 against PostgreSQL. */
@Import(TeamGanttService.class)
class TeamGanttIntegrationTest extends PostgresMigrationTest {

  private static final LocalDate START = LocalDate.of(2027, 1, 4);
  private static final LocalDate END = LocalDate.of(2027, 6, 30);

  @Autowired TeamGanttService service;

  private final UUID manager = UUID.randomUUID();
  private final UUID apprentice = UUID.randomUUID();
  private final UUID collaborator = UUID.randomUUID();
  private UUID intranet;
  private UUID other;

  @BeforeEach
  void createData() {
    intranet = project("Intranet", manager);
    other = project("Other", UUID.randomUUID());
    team(intranet, collaborator, apprentice);
    assignment(intranet, apprentice, 70, "VALIDATED", START, END);
    assignment(intranet, apprentice, 20, "REJECTED", START, END);
  }

  private UUID project(String name, UUID managerId) {
    UUID id = UUID.randomUUID();
    jdbc.update(
        """
        INSERT INTO project (id, manager_id, name, status, description, client,
                             start_date, end_date, visibility_level)
        VALUES (?, ?, ?, 'IN_PROGRESS', 'd', 'c', ?, ?, 'INTERNAL_PUBLIC')
        """,
        id, managerId, name, Date.valueOf(START), Date.valueOf(END));
    return id;
  }

  private void team(UUID project, UUID... members) {
    UUID team = UUID.randomUUID();
    jdbc.update("INSERT INTO team (id, project_id, name) VALUES (?, ?, 'Core')", team, project);
    for (UUID member : members) {
      jdbc.update("INSERT INTO team_member (team_id, user_id) VALUES (?, ?)", team, member);
    }
  }

  private void assignment(UUID project, UUID person, int rate, String status, LocalDate from, LocalDate to) {
    jdbc.update(
        """
        INSERT INTO assignment (id, project_id, apprentice_id, role, assignment_rate, start_date, end_date, status)
        VALUES (?, ?, ?, 'Developer', ?, ?, ?, ?)
        """,
        UUID.randomUUID(), project, person, rate, Date.valueOf(from), Date.valueOf(to), status);
  }

  private MemberRow row(Gantt gantt, UUID member) {
    return gantt.members().stream().filter(r -> r.userId().equals(member)).findFirst().orElseThrow();
  }

  @Test
  void drawsOneBarPerMemberAndAssignmentOverTheProjectDates() {
    Gantt gantt = service.gantt(manager, intranet, null, null);

    assertThat(gantt.from()).isEqualTo(START);
    assertThat(gantt.to()).isEqualTo(END);
    assertThat(gantt.members()).extracting(MemberRow::userId).containsExactlyInAnyOrder(apprentice, collaborator);
    assertThat(row(gantt, apprentice).assignments()).extracting(Bar::assignmentRate).containsExactly(70);
    assertThat(row(gantt, collaborator).assignments()).isEmpty();
    assertThat(row(gantt, apprentice).overloads()).isEmpty();
  }

  @Test
  void flagsThePeriodsWhereAllProjectsTogetherExceedOneHundredPercent() {
    LocalDate mar1 = LocalDate.of(2027, 3, 1);
    LocalDate mar31 = LocalDate.of(2027, 3, 31);
    assignment(other, apprentice, 40, "PROPOSED", mar1, mar31);

    Gantt gantt = service.gantt(manager, intranet, null, null);

    MemberRow row = row(gantt, apprentice);
    // The bar of the other project is not drawn here, but it counts in the total.
    assertThat(row.assignments()).hasSize(1);
    assertThat(row.overloads()).containsExactly(new RatePeriod(mar1, mar31, 110));
  }

  @Test
  void anAssignedApprenticeOutsideTheTeamsHasARowToo() {
    UUID newcomer = UUID.randomUUID();
    assignment(intranet, newcomer, 50, "PROPOSED", START, END);

    assertThat(service.gantt(manager, intranet, null, null).members()).extracting(MemberRow::userId).contains(newcomer);
  }

  @Test
  void onlyTheProjectManagerSeesIt() {
    assertThatThrownBy(() -> service.gantt(UUID.randomUUID(), intranet, null, null))
        .isInstanceOf(ForbiddenActionException.class);
    assertThatThrownBy(() -> service.gantt(manager, UUID.randomUUID(), null, null))
        .isInstanceOf(NotFoundException.class);
  }

  @Test
  void refusesAReversedPeriod() {
    assertThatThrownBy(() -> service.gantt(manager, intranet, END, START)).isInstanceOf(InvalidRequestException.class);
  }
}
