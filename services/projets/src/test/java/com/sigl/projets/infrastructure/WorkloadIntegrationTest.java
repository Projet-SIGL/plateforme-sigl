package com.sigl.projets.infrastructure;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;

import com.sigl.projets.application.ApprenticeDirectory;
import com.sigl.projets.application.ProjectService;
import com.sigl.projets.application.ProjectService.Viewer;
import com.sigl.projets.application.WorkloadService;
import com.sigl.projets.application.WorkloadService.PersonLoad;
import com.sigl.projets.application.WorkloadService.TeamLoad;
import com.sigl.projets.application.WorkloadService.Workload;
import com.sigl.projets.domain.InvalidRequestException;
import java.sql.Date;
import java.time.LocalDate;
import java.util.UUID;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.mock.mockito.MockBean;
import org.springframework.context.annotation.Import;

/** Story L05 and test case RT-49 (workload part) against PostgreSQL. */
@Import({ProjectService.class, WorkloadService.class})
class WorkloadIntegrationTest extends PostgresMigrationTest {

  private static final LocalDate FROM = LocalDate.of(2027, 1, 1);
  private static final LocalDate TO = LocalDate.of(2027, 3, 31);

  @Autowired WorkloadService service;
  @MockBean ApprenticeDirectory apprentices;

  private final UUID manager = UUID.randomUUID();
  private final UUID ap01 = UUID.randomUUID();
  private final UUID collaborator = UUID.randomUUID();
  private final Viewer management = new Viewer(UUID.randomUUID(), true, false);
  private UUID intranet;
  private UUID merger;

  @BeforeEach
  void createData() {
    intranet = project("Intranet", "INTERNAL_PUBLIC");
    merger = project("Merger", "CONFIDENTIAL");
    // RT-49: AP01 at 60 % (VALIDATED) and 30 % (PROPOSED).
    assignment(intranet, ap01, 60, "VALIDATED");
    assignment(merger, ap01, 30, "PROPOSED");
    team(intranet, "Front", ap01, collaborator);
    team(merger, "Deal", ap01);
  }

  private UUID project(String name, String visibility) {
    UUID id = UUID.randomUUID();
    jdbc.update(
        """
        INSERT INTO project (id, manager_id, name, status, description, client,
                             start_date, end_date, visibility_level)
        VALUES (?, ?, ?, 'IN_PROGRESS', 'd', 'c', ?, ?, ?)
        """,
        id, manager, name, Date.valueOf(LocalDate.of(2026, 9, 1)), Date.valueOf(LocalDate.of(2027, 8, 31)), visibility);
    return id;
  }

  private void assignment(UUID project, UUID apprentice, int rate, String status) {
    jdbc.update(
        """
        INSERT INTO assignment (id, project_id, apprentice_id, role, assignment_rate, start_date, end_date, status)
        VALUES (?, ?, ?, 'Developer', ?, ?, ?, ?)
        """,
        UUID.randomUUID(), project, apprentice, rate, Date.valueOf(FROM), Date.valueOf(TO), status);
  }

  private void team(UUID project, String name, UUID... members) {
    UUID team = UUID.randomUUID();
    jdbc.update("INSERT INTO team (id, project_id, name) VALUES (?, ?, ?)", team, project, name);
    for (UUID member : members) {
      jdbc.update("INSERT INTO team_member (team_id, user_id) VALUES (?, ?)", team, member);
    }
  }

  @Test
  void sumsTheValidatedAndProposedRatesOfAnApprentice() {
    Workload workload = service.workload(management, FROM, TO);

    assertThat(workload.apprentices()).containsExactly(new PersonLoad(ap01, 90, false));
  }

  @Test
  void showsTheLoadOfTheMembersOfVisibleTeamsOnly() {
    Workload workload = service.workload(management, FROM, TO);

    assertThat(workload.teams()).extracting(TeamLoad::teamName).containsExactly("Front");
    TeamLoad front = workload.teams().get(0);
    assertThat(front.projectName()).isEqualTo("Intranet");
    assertThat(front.members())
        .containsExactlyInAnyOrder(new PersonLoad(ap01, 90, false), new PersonLoad(collaborator, 0, false));
    assertThat(front.overloaded()).isFalse();
  }

  @Test
  void flagsALoadBeyondOneHundredPercent() {
    assignment(intranet, ap01, 20, "PROPOSED");

    Workload workload = service.workload(management, FROM, TO);

    assertThat(workload.apprentices()).containsExactly(new PersonLoad(ap01, 110, true));
    assertThat(workload.teams().get(0).overloaded()).isTrue();
  }

  @Test
  void aFullLoadIsNotAnOverload() {
    assignment(intranet, ap01, 10, "PROPOSED");

    assertThat(service.workload(management, FROM, TO).apprentices()).containsExactly(new PersonLoad(ap01, 100, false));
  }

  @Test
  void refusesAPeriodThatIsMissingReversedOrTooLong() {
    assertThatThrownBy(() -> service.workload(management, null, TO)).isInstanceOf(InvalidRequestException.class);
    assertThatThrownBy(() -> service.workload(management, TO, FROM)).isInstanceOf(InvalidRequestException.class);
    assertThatThrownBy(() -> service.workload(management, FROM, FROM.plusDays(401)))
        .isInstanceOf(InvalidRequestException.class);
  }
}
