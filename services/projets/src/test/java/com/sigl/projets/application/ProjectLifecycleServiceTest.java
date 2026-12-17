package com.sigl.projets.application;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;
import static org.mockito.Mockito.when;

import com.sigl.projets.application.ProjectLifecycleService.Caller;
import com.sigl.projets.domain.ForbiddenActionException;
import com.sigl.projets.domain.NotFoundException;
import com.sigl.projets.domain.InvalidRequestException;
import com.sigl.projets.domain.IllegalTransitionException;
import com.sigl.projets.domain.Project;
import com.sigl.projets.domain.ProjectAction;
import com.sigl.projets.domain.ProjectStatus;
import com.sigl.projets.infrastructure.ProjectRepository;
import java.util.Optional;
import java.util.UUID;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;
import org.mockito.junit.jupiter.MockitoSettings;
import org.mockito.quality.Strictness;

@ExtendWith(MockitoExtension.class)
@MockitoSettings(strictness = Strictness.LENIENT)
class ProjectLifecycleServiceTest {

  @Mock ProjectRepository projects;

  private ProjectLifecycleService service;
  private final UUID manager = UUID.randomUUID();
  private final Project project = new Project(manager, "Platform");

  @BeforeEach
  void setUp() {
    service = new ProjectLifecycleService(projects);
    when(projects.findById(project.getId())).thenReturn(Optional.of(project));
    project.apply(ProjectAction.START);
  }

  @Test
  void theManagerClosesThenArchives() {
    Caller actor = new Caller(manager, false);

    service.apply(actor, project.getId(), ProjectAction.CLOSE, null);
    service.apply(actor, project.getId(), ProjectAction.ARCHIVE, null);

    assertThat(project.getStatus()).isEqualTo(ProjectStatus.ARCHIVED);
  }

  @Test
  void anotherManagerCannotChangeTheState() {
    assertThatThrownBy(
            () -> service.apply(new Caller(UUID.randomUUID(), false), project.getId(), ProjectAction.CLOSE, null))
        .isInstanceOf(ForbiddenActionException.class);
  }

  @Test
  void anAdminReopensAClosedProject() {
    service.apply(new Caller(manager, false), project.getId(), ProjectAction.CLOSE, null);

    service.apply(new Caller(UUID.randomUUID(), true), project.getId(), ProjectAction.REOPEN, "audit finding");

    assertThat(project.getStatus()).isEqualTo(ProjectStatus.IN_PROGRESS);
  }

  @Test
  void reportsAnUnknownProject() {
    assertThatThrownBy(
            () -> service.apply(new Caller(manager, false), UUID.randomUUID(), ProjectAction.CLOSE, null))
        .isInstanceOf(NotFoundException.class);
  }

  @Test
  void theManagerCannotReopenAClosedProject() {
    service.apply(new Caller(manager, false), project.getId(), ProjectAction.CLOSE, null);

    assertThatThrownBy(
            () ->
                service.apply(
                    new Caller(manager, false), project.getId(), ProjectAction.REOPEN, "oops"))
        .isInstanceOf(ForbiddenActionException.class);
  }

  @Test
  void reopeningNeedsAReason() {
    service.apply(new Caller(manager, false), project.getId(), ProjectAction.CLOSE, null);

    assertThatThrownBy(
            () ->
                service.apply(
                    new Caller(UUID.randomUUID(), true), project.getId(), ProjectAction.REOPEN, " "))
        .isInstanceOf(InvalidRequestException.class);
  }

  @Test
  void anAdminWhoIsNotTheManagerCannotClose() {
    assertThatThrownBy(
            () ->
                service.apply(
                    new Caller(UUID.randomUUID(), true), project.getId(), ProjectAction.CLOSE, null))
        .isInstanceOf(ForbiddenActionException.class);
  }

  @Test
  void anArchivedProjectCannotMoveAgain() {
    service.apply(new Caller(manager, false), project.getId(), ProjectAction.CLOSE, null);
    service.apply(new Caller(manager, false), project.getId(), ProjectAction.ARCHIVE, null);

    assertThatThrownBy(
            () ->
                service.apply(
                    new Caller(UUID.randomUUID(), true), project.getId(), ProjectAction.REOPEN, "x"))
        .isInstanceOf(IllegalTransitionException.class);
  }

  @Test
  void suspendingNeedsAReason() {

    assertThatThrownBy(
            () -> service.apply(new Caller(manager, false), project.getId(), ProjectAction.SUSPEND, " "))
        .isInstanceOf(InvalidRequestException.class);
    assertThat(project.getStatus()).isEqualTo(ProjectStatus.IN_PROGRESS);
  }

  @Test
  void theManagerSuspendsAndResumes() {
    service.apply(new Caller(manager, false), project.getId(), ProjectAction.SUSPEND, "budget freeze");
    assertThat(project.getStatus()).isEqualTo(ProjectStatus.SUSPENDED);

    service.apply(new Caller(manager, false), project.getId(), ProjectAction.RESUME, null);
    assertThat(project.getStatus()).isEqualTo(ProjectStatus.IN_PROGRESS);
  }

  @Test
  void anAdminMayReplaceTheManagerToSuspendAndResume() {
    Caller admin = new Caller(UUID.randomUUID(), true);

    service.apply(admin, project.getId(), ProjectAction.SUSPEND, "manager absent");
    service.apply(admin, project.getId(), ProjectAction.RESUME, null);

    assertThat(project.getStatus()).isEqualTo(ProjectStatus.IN_PROGRESS);
  }

  @Test
  void anotherManagerCannotSuspend() {

    assertThatThrownBy(
            () ->
                service.apply(
                    new Caller(UUID.randomUUID(), false), project.getId(), ProjectAction.SUSPEND, "x"))
        .isInstanceOf(ForbiddenActionException.class);
  }
}
