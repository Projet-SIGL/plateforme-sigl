package com.sigl.projets.domain;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;

import java.util.UUID;
import org.junit.jupiter.api.Test;

class ProjectTest {

  private Project inProgress() {
    Project project = new Project(UUID.randomUUID(), "Platform");
    project.apply(ProjectAction.START);
    return project;
  }

  private Project closed() {
    Project project = inProgress();
    project.apply(ProjectAction.CLOSE);
    return project;
  }

  @Test
  void followsTheNominalLifecycle() {
    Project project = closed();
    assertThat(project.getStatus()).isEqualTo(ProjectStatus.CLOSED);
    project.apply(ProjectAction.ARCHIVE);
    assertThat(project.getStatus()).isEqualTo(ProjectStatus.ARCHIVED);
  }

  @Test
  void suspendsAndResumes() {
    Project project = inProgress();
    project.apply(ProjectAction.SUSPEND);
    assertThat(project.getStatus()).isEqualTo(ProjectStatus.SUSPENDED);
    project.apply(ProjectAction.RESUME);
    assertThat(project.getStatus()).isEqualTo(ProjectStatus.IN_PROGRESS);
  }

  @Test
  void reopensAClosedProject() {
    Project project = closed();
    project.apply(ProjectAction.REOPEN);
    assertThat(project.getStatus()).isEqualTo(ProjectStatus.IN_PROGRESS);
  }

  @Test
  void cannotCloseAProjectThatIsNotInProgress() {
    assertThatThrownBy(() -> new Project(UUID.randomUUID(), "P").apply(ProjectAction.CLOSE))
        .isInstanceOf(IllegalTransitionException.class);
  }

  @Test
  void cannotReopenAProjectThatIsNotClosed() {
    assertThatThrownBy(() -> inProgress().apply(ProjectAction.REOPEN))
        .isInstanceOf(IllegalTransitionException.class);
  }

  @Test
  void cannotArchiveAProjectInProgress() {
    assertThatThrownBy(() -> inProgress().apply(ProjectAction.ARCHIVE))
        .isInstanceOf(IllegalTransitionException.class);
  }

  @Test
  void anArchivedProjectIsFinal() {
    Project project = closed();
    project.apply(ProjectAction.ARCHIVE);
    for (ProjectAction action : ProjectAction.values()) {
      assertThatThrownBy(() -> project.apply(action)).isInstanceOf(IllegalTransitionException.class);
    }
  }
}
