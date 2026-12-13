package com.sigl.projets.domain;

import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.Id;
import jakarta.persistence.Table;
import java.time.LocalDate;
import java.util.UUID;

@Entity
@Table(name = "milestone")
public class Milestone {

  @Id private UUID id;

  @Column(name = "project_id", nullable = false)
  private UUID projectId;

  @Column(nullable = false)
  private String label;

  @Column(name = "due_date", nullable = false)
  private LocalDate dueDate;

  @Column(name = "reached_at")
  private LocalDate reachedAt;

  protected Milestone() {}

  /** Story C05, rule R2: a milestone falls within the project dates, both bounds included. */
  public static Milestone plan(Project project, String label, LocalDate dueDate) {
    if (label == null || label.isBlank()) {
      throw new InvalidRequestException("A milestone needs a label");
    }
    if (dueDate == null) {
      throw new InvalidRequestException("A milestone needs a due date");
    }
    if (!project.covers(dueDate)) {
      throw new InvalidRequestException(
          "The milestone must fall between the project start date and end date (R2)");
    }
    Milestone milestone = new Milestone();
    milestone.id = UUID.randomUUID();
    milestone.projectId = project.getId();
    milestone.label = label.trim();
    milestone.dueDate = dueDate;
    return milestone;
  }

  public UUID getId() {
    return id;
  }

  public UUID getProjectId() {
    return projectId;
  }

  public String getLabel() {
    return label;
  }

  public LocalDate getDueDate() {
    return dueDate;
  }

  public LocalDate getReachedAt() {
    return reachedAt;
  }
}
