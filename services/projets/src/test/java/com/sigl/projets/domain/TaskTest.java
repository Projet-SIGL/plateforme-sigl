package com.sigl.projets.domain;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;

import java.util.UUID;
import org.junit.jupiter.api.Test;

class TaskTest {

  private final UUID project = UUID.randomUUID();

  @Test
  void aNewTaskIsToDoAndUnassigned() {
    Task task = new Task(project, "  Write the API  ", " ");

    assertThat(task.getStatus()).isEqualTo(TaskStatus.TO_DO);
    assertThat(task.getTitle()).isEqualTo("Write the API");
    assertThat(task.getDescription()).isNull();
    assertThat(task.getAssigneeId()).isNull();
  }

  @Test
  void theTitleIsRequired() {
    assertThatThrownBy(() -> new Task(project, " ", null)).isInstanceOf(InvalidRequestException.class);
    assertThatThrownBy(() -> new Task(project, null, null)).isInstanceOf(InvalidRequestException.class);
  }

  @Test
  void theTitleAndDescriptionHaveALimit() {
    assertThatThrownBy(() -> new Task(project, "x".repeat(Task.MAX_TITLE_LENGTH + 1), null))
        .isInstanceOf(InvalidRequestException.class);
    assertThatThrownBy(() -> new Task(project, "API", "x".repeat(Task.MAX_DESCRIPTION_LENGTH + 1)))
        .isInstanceOf(InvalidRequestException.class);
  }

  @Test
  void anAssignmentNeedsSomeone() {
    Task task = new Task(project, "API", null);

    assertThatThrownBy(() -> task.assignTo(null)).isInstanceOf(InvalidRequestException.class);
  }
}
