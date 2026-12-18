package com.sigl.projets.infrastructure;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;

import com.sigl.projets.application.ApprenticeDirectory;
import com.sigl.projets.application.ProjectService;
import com.sigl.projets.application.ProjectService.Viewer;
import com.sigl.projets.application.TaskService;
import com.sigl.projets.domain.ForbiddenActionException;
import com.sigl.projets.domain.Task;
import com.sigl.projets.domain.TaskStatus;
import java.sql.Date;
import java.time.LocalDate;
import java.util.List;
import java.util.Map;
import java.util.UUID;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.autoconfigure.orm.jpa.TestEntityManager;
import org.springframework.boot.test.mock.mockito.MockBean;
import org.springframework.context.annotation.Import;
import org.springframework.dao.DataIntegrityViolationException;

/** Story C04 against PostgreSQL: tasks are kept, grouped by state and shown to the assignee. */
@Import({ProjectService.class, TaskService.class})
class TaskBoardIntegrationTest extends PostgresMigrationTest {

  @Autowired TaskService service;
  @Autowired TaskRepository tasks;
  @Autowired TestEntityManager entities;
  @MockBean ApprenticeDirectory apprentices;

  private final UUID manager = UUID.randomUUID();
  private final UUID member = UUID.randomUUID();
  private final UUID outsider = UUID.randomUUID();
  private UUID project;

  @BeforeEach
  void createProject() {
    project = UUID.randomUUID();
    jdbc.update(
        """
        INSERT INTO project (id, manager_id, name, status, description, client,
                             start_date, end_date, visibility_level)
        VALUES (?, ?, ?, 'IN_PROGRESS', 'Intranet', 'client', ?, ?, 'RESTRICTED')
        """,
        project, manager, "Project " + project, Date.valueOf(LocalDate.of(2026, 9, 1)), Date.valueOf(LocalDate.of(2027, 6, 30)));
    UUID team = UUID.randomUUID();
    jdbc.update("INSERT INTO team (id, project_id, name) VALUES (?, ?, 'Back-end')", team, project);
    jdbc.update("INSERT INTO team_member (team_id, user_id) VALUES (?, ?)", team, member);
  }

  @Test
  void theBoardGroupsTheTasksByStateWithTheirAssignee() {
    Task api = service.create(manager, project, "Write the API", null, member);
    Task tests = service.create(manager, project, "Write the tests", null, null);
    tasks.flush();
    jdbc.update("UPDATE task SET status = 'IN_REVIEW' WHERE id = ?", tests.getId());
    entities.clear();

    Map<TaskStatus, List<Task>> board = service.board(new Viewer(member, false, false), project);

    assertThat(board).containsOnlyKeys(TaskStatus.values());
    assertThat(board.get(TaskStatus.TO_DO)).extracting(Task::getId).containsExactly(api.getId());
    assertThat(board.get(TaskStatus.TO_DO).get(0).getAssigneeId()).isEqualTo(member);
    assertThat(board.get(TaskStatus.IN_REVIEW)).extracting(Task::getId).containsExactly(tests.getId());
    assertThat(board.get(TaskStatus.IN_PROGRESS)).isEmpty();
  }

  @Test
  void anAssignedTaskShowsInTheMembersTasks() {
    Task api = service.create(manager, project, "Write the API", null, null);
    service.assign(manager, project, api.getId(), member);
    tasks.flush();

    assertThat(service.assignedTo(member)).extracting(Task::getId).containsExactly(api.getId());
    assertThat(service.assignedTo(outsider)).isEmpty();
  }

  @Test
  void theBoardOfAHiddenProjectIsRefused() {
    assertThatThrownBy(() -> service.board(new Viewer(outsider, false, false), project))
        .isInstanceOf(ForbiddenActionException.class);
  }

  @Test
  void theDatabaseRefusesAnUnknownState() {
    Task api = service.create(manager, project, "Write the API", null, null);
    tasks.flush();

    assertThatThrownBy(() -> jdbc.update("UPDATE task SET status = 'BLOCKED' WHERE id = ?", api.getId()))
        .isInstanceOf(DataIntegrityViolationException.class);
  }
}
