package com.sigl.notifications.domain;

import java.time.LocalDate;
import java.util.UUID;
import org.springframework.data.annotation.Id;
import org.springframework.data.mongodb.core.index.Indexed;
import org.springframework.data.mongodb.core.mapping.Document;

/** What this service keeps of a validated AffectationDécidée to remind of the appraisal (A05). */
@Document("validated_assignments")
public class ValidatedAssignment {

  @Id private UUID assignmentId;
  private UUID projectManagerId;
  /** Id of the apprentice file, not a Keycloak account. */
  private UUID apprenticeId;
  @Indexed private LocalDate endDate;

  protected ValidatedAssignment() {}

  public ValidatedAssignment(
      UUID assignmentId, UUID projectManagerId, UUID apprenticeId, LocalDate endDate) {
    this.assignmentId = assignmentId;
    this.projectManagerId = projectManagerId;
    this.apprenticeId = apprenticeId;
    this.endDate = endDate;
  }

  public UUID getAssignmentId() {
    return assignmentId;
  }

  public UUID getProjectManagerId() {
    return projectManagerId;
  }

  public UUID getApprenticeId() {
    return apprenticeId;
  }

  public LocalDate getEndDate() {
    return endDate;
  }
}
