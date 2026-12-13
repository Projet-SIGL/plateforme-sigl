package com.sigl.projets.infrastructure;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;

import com.sigl.projets.domain.Milestone;
import com.sigl.projets.domain.Project;
import com.sigl.projets.domain.VisibilityLevel;
import java.sql.Date;
import java.time.LocalDate;
import java.util.UUID;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.dao.DataIntegrityViolationException;

/** Migration V3: the trigger keeps a milestone within the dates of its project (rule R2). */
class MilestoneMigrationTest extends PostgresMigrationTest {

  private static final LocalDate START = LocalDate.of(2026, 9, 1);
  private static final LocalDate END = LocalDate.of(2027, 6, 30);

  @Autowired ProjectRepository projects;
  @Autowired MilestoneRepository milestones;

  private UUID projectId;

  @BeforeEach
  void createProject() {
    projectId = insertProject("Intranet", START, END);
  }

  private UUID insertMilestone(UUID project, LocalDate dueDate) {
    UUID id = UUID.randomUUID();
    jdbc.update(
        "INSERT INTO milestone (id, project_id, label, due_date) VALUES (?, ?, 'Kick-off', ?)",
        id,
        project,
        Date.valueOf(dueDate));
    return id;
  }

  @Test
  void mappedMilestoneIsSavedAndReadBack() {
    Project project =
        Project.create(
            UUID.randomUUID(),
            "Extranet",
            "New extranet",
            "IT department",
            START,
            END,
            VisibilityLevel.INTERNAL_PUBLIC);
    projects.saveAndFlush(project);
    Milestone milestone = Milestone.plan(project, "Kick-off", START.plusDays(7));
    milestones.saveAndFlush(milestone);

    assertThat(milestones.findById(milestone.getId()))
        .hasValueSatisfying(saved -> assertThat(saved.getDueDate()).isEqualTo(START.plusDays(7)));
  }

  @Test
  void acceptsMilestoneOnBothProjectBounds() {
    insertMilestone(projectId, START);
    insertMilestone(projectId, END);

    assertThat(jdbc.queryForObject("SELECT count(*) FROM milestone", Integer.class)).isEqualTo(2);
  }

  @Test
  void rejectsMilestoneBeforeProjectStart() {
    assertThatThrownBy(() -> insertMilestone(projectId, START.minusDays(1)))
        .isInstanceOf(DataIntegrityViolationException.class)
        .hasMessageContaining("(R2)");
  }

  @Test
  void rejectsMilestoneAfterProjectEnd() {
    assertThatThrownBy(() -> insertMilestone(projectId, END.plusDays(1)))
        .isInstanceOf(DataIntegrityViolationException.class)
        .hasMessageContaining("(R2)");
  }

  @Test
  void rejectsMovingDueDateOutsideProject() {
    UUID milestoneId = insertMilestone(projectId, START);

    assertThatThrownBy(
            () ->
                jdbc.update(
                    "UPDATE milestone SET due_date = ? WHERE id = ?",
                    Date.valueOf(END.plusDays(1)),
                    milestoneId))
        .isInstanceOf(DataIntegrityViolationException.class)
        .hasMessageContaining("(R2)");
  }

  @Test
  void rejectsMovingMilestoneToProjectThatDoesNotCoverItsDueDate() {
    UUID milestoneId = insertMilestone(projectId, START);
    UUID laterProject = insertProject("Extranet", END, END.plusMonths(6));

    assertThatThrownBy(
            () ->
                jdbc.update(
                    "UPDATE milestone SET project_id = ? WHERE id = ?", laterProject, milestoneId))
        .isInstanceOf(DataIntegrityViolationException.class)
        .hasMessageContaining("(R2)");
  }
}
