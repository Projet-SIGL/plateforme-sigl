package com.sigl.projets.domain;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;

import java.time.LocalDate;
import java.util.UUID;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.ValueSource;

class MilestoneTest {

  private final Project project =
      Project.create(
          UUID.randomUUID(), "Intranet", "Nouvel intranet", "DSI", LocalDate.of(2030, 4, 1),
          LocalDate.of(2030, 6, 30), VisibilityLevel.INTERNAL_PUBLIC);

  @Test
  void aMilestoneInsideTheProjectIsPlanned() {
    Milestone milestone = Milestone.plan(project, " Recette V1 ", LocalDate.of(2030, 5, 15));

    assertThat(milestone.getProjectId()).isEqualTo(project.getId());
    assertThat(milestone.getLabel()).isEqualTo("Recette V1");
    assertThat(milestone.getReachedAt()).isNull();
  }

  @ParameterizedTest
  @ValueSource(strings = {"2030-04-01", "2030-06-30"})
  void r2AcceptsTheProjectBounds(String date) {
    assertThat(Milestone.plan(project, "Borne", LocalDate.parse(date)).getDueDate())
        .isEqualTo(LocalDate.parse(date));
  }

  @ParameterizedTest
  @ValueSource(strings = {"2030-03-31", "2030-07-01"})
  void r2RefusesADateOutsideTheProject(String date) {
    assertThatThrownBy(() -> Milestone.plan(project, "Hors projet", LocalDate.parse(date)))
        .isInstanceOf(InvalidRequestException.class)
        .hasMessageContaining("R2");
  }

  @Test
  void aLabelAndADateAreRequired() {
    assertThatThrownBy(() -> Milestone.plan(project, " ", LocalDate.of(2030, 5, 15)))
        .isInstanceOf(InvalidRequestException.class);
    assertThatThrownBy(() -> Milestone.plan(project, "Recette", null))
        .isInstanceOf(InvalidRequestException.class);
  }
}
