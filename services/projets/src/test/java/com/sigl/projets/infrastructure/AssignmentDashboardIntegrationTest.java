package com.sigl.projets.infrastructure;

import static org.assertj.core.api.Assertions.assertThat;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.eq;
import static org.mockito.Mockito.when;

import com.sigl.projets.application.ApprenticeDirectory;
import com.sigl.projets.application.AssignmentDashboardService;
import com.sigl.projets.application.AssignmentDashboardService.AlertReason;
import com.sigl.projets.application.AssignmentDashboardService.ApprenticeLoad;
import com.sigl.projets.application.AssignmentDashboardService.Line;
import com.sigl.projets.application.ProjectService;
import com.sigl.projets.application.ProjectService.Viewer;
import com.sigl.projets.application.ScheduleConflictDetector;
import com.sigl.projets.domain.ScheduleConflict;
import java.sql.Date;
import java.time.LocalDate;
import java.util.List;
import java.util.UUID;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.mock.mockito.MockBean;
import org.springframework.context.annotation.Import;

/** Story R07 and test case RT-49 against PostgreSQL. */
@Import({ProjectService.class, AssignmentDashboardService.class})
class AssignmentDashboardIntegrationTest extends PostgresMigrationTest {

  private static final LocalDate FROM = LocalDate.of(2027, 1, 1);
  private static final LocalDate TO = LocalDate.of(2027, 3, 31);

  @Autowired AssignmentDashboardService service;
  @MockBean ApprenticeDirectory apprentices;
  @MockBean ScheduleConflictDetector conflicts;

  private final UUID manager = UUID.randomUUID();
  private final UUID ap01 = UUID.randomUUID();
  private final UUID ap02 = UUID.randomUUID();
  private final Viewer management = new Viewer(UUID.randomUUID(), true, false);
  private UUID intranet;
  private UUID merger;

  @BeforeEach
  void createData() {
    intranet = project("Intranet", "INTERNAL_PUBLIC");
    merger = project("Merger", "CONFIDENTIAL");
    // RT-49: AP01 at 60 % (VALIDATED) and 30 % (PROPOSED) over the same weeks.
    assignment(intranet, ap01, 60, "VALIDATED", FROM, TO);
    assignment(merger, ap01, 30, "PROPOSED", FROM, TO);
    // Rejected and ended assignments never count; AP02 is out of the period.
    assignment(intranet, ap01, 50, "REJECTED", FROM, TO);
    assignment(intranet, ap02, 40, "VALIDATED", LocalDate.of(2027, 6, 1), LocalDate.of(2027, 6, 30));
  }

  private UUID project(String name, String visibility) {
    UUID id = UUID.randomUUID();
    jdbc.update(
        """
        INSERT INTO project (id, manager_id, name, status, description, client,
                             start_date, end_date, visibility_level)
        VALUES (?, ?, ?, 'IN_PROGRESS', 'd', 'c', ?, ?, ?)
        """,
        id, manager, name + " " + id, Date.valueOf(LocalDate.of(2026, 9, 1)), Date.valueOf(LocalDate.of(2027, 8, 31)), visibility);
    return id;
  }

  private void assignment(UUID project, UUID apprentice, int rate, String status, LocalDate start, LocalDate end) {
    jdbc.update(
        """
        INSERT INTO assignment (id, project_id, apprentice_id, role, assignment_rate, start_date, end_date, status)
        VALUES (?, ?, ?, 'Developer', ?, ?, ?, ?)
        """,
        UUID.randomUUID(), project, apprentice, rate, Date.valueOf(start), Date.valueOf(end), status);
  }

  @Test
  void showsEachApprenticesProjectsRatesAndTotal() {
    List<ApprenticeLoad> loads = service.dashboard(management, FROM, TO);

    assertThat(loads).extracting(ApprenticeLoad::apprenticeId).containsExactly(ap01);
    ApprenticeLoad load = loads.get(0);
    assertThat(load.totalRate()).isEqualTo(90);
    assertThat(load.assignments()).extracting(Line::assignmentRate).containsExactlyInAnyOrder(60, 30);
    assertThat(load.alerts()).isEmpty();
  }

  @Test
  void aConfidentialProjectCountsButIsNotNamed() {
    ApprenticeLoad load = service.dashboard(management, FROM, TO).get(0);

    Line confidential = load.assignments().stream().filter(l -> l.projectId().equals(merger)).findFirst().orElseThrow();
    Line visible = load.assignments().stream().filter(l -> l.projectId().equals(intranet)).findFirst().orElseThrow();
    assertThat(confidential.projectName()).isNull();
    assertThat(visible.projectName()).startsWith("Intranet");
  }

  @Test
  void aFullLoadIsFlagged() {
    assignment(intranet, ap01, 10, "PROPOSED", LocalDate.of(2027, 2, 1), LocalDate.of(2027, 2, 5));

    ApprenticeLoad load = service.dashboard(management, FROM, TO).get(0);

    assertThat(load.totalRate()).isEqualTo(100);
    assertThat(load.alerts()).extracting(a -> a.reason()).containsExactly(AlertReason.FULL_LOAD);
  }

  @Test
  void changingThePeriodRecomputesRatesAndAlerts() {
    assignment(intranet, ap01, 10, "PROPOSED", LocalDate.of(2027, 2, 1), LocalDate.of(2027, 2, 5));

    ApprenticeLoad january = service.dashboard(management, FROM, LocalDate.of(2027, 1, 31)).get(0);

    assertThat(january.totalRate()).isEqualTo(90);
    assertThat(january.alerts()).isEmpty();
    assertThat(service.dashboard(management, LocalDate.of(2027, 6, 1), LocalDate.of(2027, 6, 30)))
        .extracting(ApprenticeLoad::apprenticeId)
        .containsExactly(ap02);
  }

  @Test
  void aMilestoneDuringSchoolIsFlaggedWithItsReason() {
    LocalDate due = LocalDate.of(2027, 2, 15);
    jdbc.update(
        "INSERT INTO milestone (id, project_id, label, due_date) VALUES (?, ?, 'Demo', ?)",
        UUID.randomUUID(), intranet, Date.valueOf(due));
    when(conflicts.conflictsOn(eq(intranet), eq(due))).thenReturn(List.of(new ScheduleConflict(ap01, due, "CLASS")));
    when(conflicts.conflictsOn(eq(merger), any())).thenReturn(List.of());

    ApprenticeLoad load = service.dashboard(management, FROM, TO).get(0);

    assertThat(load.alerts()).singleElement().satisfies(alert -> {
      assertThat(alert.reason()).isEqualTo(AlertReason.SCHEDULE_CONFLICT);
      assertThat(alert.projectId()).isEqualTo(intranet);
      assertThat(alert.date()).isEqualTo(due);
      assertThat(alert.calendarEventType()).isEqualTo("CLASS");
    });
  }
}
