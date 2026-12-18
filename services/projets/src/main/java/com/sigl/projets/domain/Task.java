package com.sigl.projets.domain;

import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.EnumType;
import jakarta.persistence.Enumerated;
import jakarta.persistence.Id;
import jakarta.persistence.Table;
import java.util.UUID;

/** A unit of work of a project, assigned to a member (story C04). */
@Entity
@Table(name = "task")
public class Task {

  public static final int MAX_TITLE_LENGTH = 200;
  public static final int MAX_DESCRIPTION_LENGTH = 2000;

  @Id private UUID id;

  @Column(name = "project_id", nullable = false)
  private UUID projectId;

  @Column(nullable = false, length = MAX_TITLE_LENGTH)
  private String title;

  @Column(length = MAX_DESCRIPTION_LENGTH)
  private String description;

  @Column(name = "assignee_id")
  private UUID assigneeId;

  @Enumerated(EnumType.STRING)
  @Column(nullable = false)
  private TaskStatus status;

  protected Task() {}

  /** A new task starts in TO_DO (task state diagram, "créer"). */
  public Task(UUID projectId, String title, String description) {
    String cleanTitle = title == null ? "" : title.strip();
    if (cleanTitle.isEmpty() || cleanTitle.length() > MAX_TITLE_LENGTH) {
      throw new InvalidRequestException("A task needs a title of 1 to " + MAX_TITLE_LENGTH + " characters");
    }
    String cleanDescription = description == null || description.isBlank() ? null : description.strip();
    if (cleanDescription != null && cleanDescription.length() > MAX_DESCRIPTION_LENGTH) {
      throw new InvalidRequestException("The description is limited to " + MAX_DESCRIPTION_LENGTH + " characters");
    }
    this.id = UUID.randomUUID();
    this.projectId = projectId;
    this.title = cleanTitle;
    this.description = cleanDescription;
    this.status = TaskStatus.TO_DO;
  }

  /** The caller has checked that the assignee is a member of the project. */
  public void assignTo(UUID memberId) {
    if (memberId == null) {
      throw new InvalidRequestException("The assignee is required");
    }
    this.assigneeId = memberId;
  }

  public UUID getId() {
    return id;
  }

  public UUID getProjectId() {
    return projectId;
  }

  public String getTitle() {
    return title;
  }

  public String getDescription() {
    return description;
  }

  public UUID getAssigneeId() {
    return assigneeId;
  }

  public TaskStatus getStatus() {
    return status;
  }
}
