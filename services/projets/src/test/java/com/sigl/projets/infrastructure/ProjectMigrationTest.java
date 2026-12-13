package com.sigl.projets.infrastructure;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;

import com.sigl.projets.domain.Project;
import com.sigl.projets.domain.VisibilityLevel;
import java.time.LocalDate;
import java.util.UUID;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.dao.DataIntegrityViolationException;
import org.springframework.dao.DuplicateKeyException;

/** Migration V2: project details, unique name whatever the case, dates in order. */
class ProjectMigrationTest extends PostgresMigrationTest {

  private static final LocalDate START = LocalDate.of(2026, 9, 1);
  private static final LocalDate END = LocalDate.of(2027, 6, 30);

  @Autowired ProjectRepository projects;

  @Test
  void mappedProjectIsSavedAndReadBack() {
    Project project =
        Project.create(
            UUID.randomUUID(),
            "Intranet",
            "New intranet",
            "IT department",
            START,
            END,
            VisibilityLevel.INTERNAL_PUBLIC);
    projects.saveAndFlush(project);

    assertThat(projects.findById(project.getId()))
        .hasValueSatisfying(
            saved -> {
              assertThat(saved.getStartDate()).isEqualTo(START);
              assertThat(saved.getVisibilityLevel()).isEqualTo(VisibilityLevel.INTERNAL_PUBLIC);
            });
  }

  @Test
  void rejectsSecondProjectWithSameNameInAnotherCase() {
    insertProject("Intranet", START, END);

    assertThatThrownBy(() -> insertProject("INTRANET", START, END))
        .isInstanceOf(DuplicateKeyException.class)
        .hasMessageContaining("project_name_unique");
  }

  @Test
  void acceptsProjectsWithDifferentNames() {
    insertProject("Intranet", START, END);
    insertProject("Extranet", START, END);

    assertThat(jdbc.queryForObject("SELECT count(*) FROM project", Integer.class)).isEqualTo(2);
  }

  @Test
  void nameLookupIgnoresCaseLikeTheIndex() {
    insertProject("Intranet", START, END);

    assertThat(projects.existsByNameIgnoreCase("iNtRaNeT")).isTrue();
    assertThat(projects.existsByNameIgnoreCase("Extranet")).isFalse();
  }

  @Test
  void rejectsEndDateBeforeStartDate() {
    assertThatThrownBy(() -> insertProject("Intranet", END, START))
        .isInstanceOf(DataIntegrityViolationException.class)
        .hasMessageContaining("project_dates_check");
  }

  @Test
  void acceptsProjectEndingOnItsStartDate() {
    insertProject("One-day project", START, START);

    assertThat(jdbc.queryForObject("SELECT count(*) FROM project", Integer.class)).isEqualTo(1);
  }
}
