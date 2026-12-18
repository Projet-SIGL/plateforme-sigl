package com.sigl.projets.application;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.never;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

import com.sigl.projets.domain.ForbiddenActionException;
import com.sigl.projets.domain.IllegalTransitionException;
import com.sigl.projets.domain.InvalidRequestException;
import com.sigl.projets.domain.NotFoundException;
import com.sigl.projets.domain.Project;
import com.sigl.projets.domain.ProjectStatus;
import com.sigl.projets.domain.Task;
import com.sigl.projets.domain.Team;
import com.sigl.projets.domain.VisibilityLevel;
import com.sigl.projets.infrastructure.ProjectRepository;
import com.sigl.projets.infrastructure.TaskRepository;
import com.sigl.projets.infrastructure.TeamRepository;
import java.time.LocalDate;
import java.util.List;
import java.util.Optional;
import java.util.Set;
import java.util.UUID;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;
import org.mockito.junit.jupiter.MockitoSettings;
import org.mockito.quality.Strictness;
import org.springframework.test.util.ReflectionTestUtils;

@ExtendWith(MockitoExtension.class)
@MockitoSettings(strictness = Strictness.LENIENT)
class TaskServiceTest {

  @Mock TaskRepository tasks;
  @Mock ProjectRepository projects;
  @Mock TeamRepository teams;
  @Mock ProjectService projectService;

  private final UUID manager = UUID.randomUUID();
  private final UUID member = UUID.randomUUID();
  private Project project;

  @BeforeEach
  void setUp() {
    project =
        Project.create(manager, "Intranet", "New intranet", "DSI", LocalDate.of(2026, 9, 1), LocalDate.of(2027, 6, 30),
            VisibilityLevel.INTERNAL_PUBLIC);
    Team team = new Team(project.getId(), "Back-end");
    team.replaceMembers(Set.of(member));
    when(projects.findById(project.getId())).thenReturn(Optional.of(project));
    when(teams.findByProjectIdOrderByName(project.getId())).thenReturn(List.of(team));
    when(tasks.save(any())).thenAnswer(invocation -> invocation.getArgument(0));
  }

  private TaskService service() {
    return new TaskService(tasks, projects, teams, projectService);
  }

  @Test
  void theManagerCreatesATaskToDo() {
    Task task = service().create(manager, project.getId(), "Write the API", null, null);

    assertThat(task.getProjectId()).isEqualTo(project.getId());
    assertThat(task.getAssigneeId()).isNull();
  }

  @Test
  void theManagerCreatesATaskForAMember() {
    assertThat(service().create(manager, project.getId(), "API", null, member).getAssigneeId()).isEqualTo(member);
  }

  @Test
  void aTaskCannotBeAssignedOutsideTheProject() {
    UUID outsider = UUID.randomUUID();

    assertThatThrownBy(() -> service().create(manager, project.getId(), "API", null, outsider))
        .isInstanceOf(InvalidRequestException.class);
    verify(tasks, never()).save(any());
  }

  @Test
  void theManagerAssignsAnExistingTaskToAMember() {
    Task task = new Task(project.getId(), "API", null);
    when(tasks.findByIdAndProjectId(task.getId(), project.getId())).thenReturn(Optional.of(task));

    assertThat(service().assign(manager, project.getId(), task.getId(), member).getAssigneeId()).isEqualTo(member);
  }

  @Test
  void theManagerMayTakeATaskThemselves() {
    Task task = new Task(project.getId(), "API", null);
    when(tasks.findByIdAndProjectId(task.getId(), project.getId())).thenReturn(Optional.of(task));

    assertThat(service().assign(manager, project.getId(), task.getId(), manager).getAssigneeId()).isEqualTo(manager);
  }

  @Test
  void aTaskOfAnotherProjectIsNotFound() {
    when(tasks.findByIdAndProjectId(any(), any())).thenReturn(Optional.empty());

    assertThatThrownBy(() -> service().assign(manager, project.getId(), UUID.randomUUID(), member))
        .isInstanceOf(NotFoundException.class);
  }

  @Test
  void aMemberWhoIsNotTheManagerCannotCreateOrAssign() {
    assertThatThrownBy(() -> service().create(member, project.getId(), "API", null, null))
        .isInstanceOf(ForbiddenActionException.class);
    assertThatThrownBy(() -> service().assign(member, project.getId(), UUID.randomUUID(), member))
        .isInstanceOf(ForbiddenActionException.class);
  }

  @Test
  void anUnknownProjectGetsTheSameRefusal() {
    assertThatThrownBy(() -> service().create(manager, UUID.randomUUID(), "API", null, null))
        .isInstanceOf(ForbiddenActionException.class);
  }

  @Test
  void aClosedProjectGetsNoNewTask() {
    ReflectionTestUtils.setField(project, "status", ProjectStatus.CLOSED);

    assertThatThrownBy(() -> service().create(manager, project.getId(), "API", null, null))
        .isInstanceOf(IllegalTransitionException.class);
  }
}
