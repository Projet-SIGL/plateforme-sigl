package com.sigl.projets.infrastructure;

import static org.assertj.core.api.Assertions.assertThat;

import com.sigl.projets.application.ApprenticeDirectory;
import com.sigl.projets.application.AssignmentDashboardService;
import com.sigl.projets.application.AssignmentDashboardService.AlertReason;
import com.sigl.projets.application.PortfolioService;
import com.sigl.projets.application.PortfolioService.LateMilestone;
import com.sigl.projets.application.PortfolioService.Portfolio;
import com.sigl.projets.application.PortfolioService.PortfolioAlert;
import com.sigl.projets.application.ProjectService;
import com.sigl.projets.application.ProjectService.Viewer;
import com.sigl.projets.application.ScheduleConflictDetector;
import com.sigl.projets.domain.ProjectStatus;
import java.sql.Date;
import java.time.LocalDate;
import java.util.UUID;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.mock.mockito.MockBean;
import org.springframework.context.annotation.Import;

/** Story L04 and test case RT-49 (portfolio part) against PostgreSQL. */
@Import({ProjectService.class, AssignmentDashboardService.class, PortfolioService.class})
class PortfolioIntegrationTest extends PostgresMigrationTest {

  private static final LocalDate TODAY = LocalDate.of(2027, 2, 15);

  @Autowired PortfolioService service;
  @MockBean ApprenticeDirectory apprentices;
  @MockBean ScheduleConflictDetector conflicts;

  private final UUID manager = UUID.randomUUID();
  private final Viewer management = new Viewer(UUID.randomUUID(), true, false);
  private UUID intranet;
  private UUID merger;

  @BeforeEach
  void createData() {
    intranet = project("Intranet", "IN_PROGRESS", "INTERNAL_PUBLIC");
    merger = project("Merger", "IN_PROGRESS", "CONFIDENTIAL");
    project("Draft", "DRAFT", "INTERNAL_PUBLIC");
  }

  private UUID project(String name, String status, String visibility) {
    UUID id = UUID.randomUUID();
    jdbc.update(
        """
        INSERT INTO project (id, manager_id, name, status, description, client,
                             start_date, end_date, visibility_level)
        VALUES (?, ?, ?, ?, 'd', 'c', ?, ?, ?)
        """,
        id, manager, name + " " + id, status, Date.valueOf(LocalDate.of(2026, 9, 1)),
        Date.valueOf(LocalDate.of(2027, 8, 31)), visibility);
    return id;
  }

  private void milestone(UUID project, String label, LocalDate due, LocalDate reached) {
    jdbc.update(
        "INSERT INTO milestone (id, project_id, label, due_date, reached_at) VALUES (?, ?, ?, ?, ?)",
        UUID.randomUUID(), project, label, Date.valueOf(due), reached == null ? null : Date.valueOf(reached));
  }

  private void assignment(UUID project, UUID apprentice, int rate) {
    jdbc.update(
        """
        INSERT INTO assignment (id, project_id, apprentice_id, role, assignment_rate, start_date, end_date, status)
        VALUES (?, ?, ?, 'Developer', ?, ?, ?, 'VALIDATED')
        """,
        UUID.randomUUID(), project, apprentice, rate, Date.valueOf(TODAY), Date.valueOf(TODAY.plusDays(30)));
  }

  @Test
  void countsTheVisibleProjectsByStatus() {
    Portfolio portfolio = service.portfolio(management, TODAY, null, null);

    assertThat(portfolio.projectsByStatus())
        .containsEntry(ProjectStatus.IN_PROGRESS, 1L)
        .containsEntry(ProjectStatus.DRAFT, 1L)
        .containsEntry(ProjectStatus.CLOSED, 0L);
  }

  @Test
  void listsTheMilestonesPastDueAndNotReached() {
    milestone(intranet, "Mock-ups", LocalDate.of(2027, 2, 1), null);
    milestone(intranet, "Kick-off", LocalDate.of(2027, 1, 10), LocalDate.of(2027, 1, 9));
    milestone(intranet, "Release", LocalDate.of(2027, 3, 1), null);
    milestone(intranet, "Due today", TODAY, null);

    Portfolio portfolio = service.portfolio(management, TODAY, null, null);

    assertThat(portfolio.lateMilestones()).extracting(LateMilestone::label).containsExactly("Mock-ups");
    LateMilestone late = portfolio.lateMilestones().get(0);
    assertThat(late.projectId()).isEqualTo(intranet);
    assertThat(late.projectName()).startsWith("Intranet");
    assertThat(late.dueDate()).isEqualTo(LocalDate.of(2027, 2, 1));
  }

  @Test
  void aHiddenConfidentialProjectIsLeftOutEverywhere() {
    milestone(merger, "Secret milestone", LocalDate.of(2027, 2, 1), null);

    Portfolio portfolio = service.portfolio(management, TODAY, null, null);

    assertThat(portfolio.projectsByStatus().values().stream().mapToLong(Long::longValue).sum()).isEqualTo(2);
    assertThat(portfolio.lateMilestones()).isEmpty();
  }

  @Test
  void showsTheFullLoadAlertsOfTheComingMonths() {
    UUID apprentice = UUID.randomUUID();
    assignment(intranet, apprentice, 60);
    assignment(merger, apprentice, 40);

    Portfolio portfolio = service.portfolio(management, TODAY, null, null);

    assertThat(portfolio.alertsFrom()).isEqualTo(TODAY);
    assertThat(portfolio.alertsTo()).isEqualTo(TODAY.plusDays(90));
    assertThat(portfolio.alerts())
        .extracting(PortfolioAlert::apprenticeId, PortfolioAlert::reason)
        .containsExactly(org.assertj.core.groups.Tuple.tuple(apprentice, AlertReason.FULL_LOAD));
  }
}
