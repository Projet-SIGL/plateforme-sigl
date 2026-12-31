package com.sigl.projets.domain;

import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.EnumType;
import jakarta.persistence.Enumerated;
import jakarta.persistence.Id;
import jakarta.persistence.Table;
import java.time.LocalDate;
import java.util.UUID;

/**
 * An apprentice positioned on a project with a role, a rate and a period (story C06). It starts
 * PROPOSED; the apprenticeship master validates or rejects it (R6, story M02), and a validated
 * assignment can end before its end date.
 */
@Entity
@Table(name = "assignment")
public class Assignment {

  public static final int MAX_ROLE_LENGTH = 100;

  @Id private UUID id;

  @Column(name = "project_id", nullable = false)
  private UUID projectId;

  /**
   * Id of the apprentice file (Apprentice.id in the Apprentis service), not the Keycloak account,
   * which is Apprentice.userId (PPO decision on #172).
   */
  @Column(name = "apprentice_id", nullable = false)
  private UUID apprenticeId;

  @Column(nullable = false)
  private String role;

  @Column(name = "assignment_rate", nullable = false)
  private int assignmentRate;

  @Column(name = "start_date", nullable = false)
  private LocalDate startDate;

  @Column(name = "end_date", nullable = false)
  private LocalDate endDate;

  @Enumerated(EnumType.STRING)
  @Column(nullable = false)
  private AssignmentStatus status;

  protected Assignment() {}

  public Assignment(
      UUID projectId,
      UUID apprenticeId,
      String role,
      int assignmentRate,
      LocalDate startDate,
      LocalDate endDate) {
    if (projectId == null || apprenticeId == null) {
      throw new InvalidRequestException("An assignment needs a project and an apprentice");
    }
    if (role == null || role.isBlank() || role.trim().length() > MAX_ROLE_LENGTH) {
      throw new InvalidRequestException(
          "An assignment needs a role of at most " + MAX_ROLE_LENGTH + " characters");
    }
    if (assignmentRate <= 0 || assignmentRate > 100) {
      throw new InvalidRequestException("The assignment rate must be between 1 and 100 %");
    }
    if (startDate == null || endDate == null || startDate.isAfter(endDate)) {
      throw new InvalidRequestException("The start date must not be after the end date");
    }
    this.id = UUID.randomUUID();
    this.projectId = projectId;
    this.apprenticeId = apprenticeId;
    this.role = role.trim();
    this.assignmentRate = assignmentRate;
    this.startDate = startDate;
    this.endDate = endDate;
    this.status = AssignmentStatus.PROPOSED;
  }

  /** R6: only a proposed assignment can be decided. Who may decide is checked by the caller. */
  public void validate() {
    requireStatus(AssignmentStatus.PROPOSED, "Only a proposed assignment can be validated");
    status = AssignmentStatus.VALIDATED;
  }

  public void reject() {
    requireStatus(AssignmentStatus.PROPOSED, "Only a proposed assignment can be rejected");
    status = AssignmentStatus.REJECTED;
  }

  /** Ends a validated assignment early: {@code lastDay} becomes its end date. */
  public void end(LocalDate lastDay) {
    requireStatus(AssignmentStatus.VALIDATED, "Only a validated assignment can be ended");
    if (lastDay == null || lastDay.isBefore(startDate) || lastDay.isAfter(endDate)) {
      throw new InvalidRequestException("The last day must fall within the assignment period");
    }
    endDate = lastDay;
    status = AssignmentStatus.ENDED;
  }

  /** True when the assignment shares at least one day with the period (both bounds included). */
  public boolean overlaps(LocalDate from, LocalDate to) {
    return !startDate.isAfter(to) && !endDate.isBefore(from);
  }

  private void requireStatus(AssignmentStatus expected, String message) {
    if (status != expected) {
      throw new IllegalTransitionException(message);
    }
  }

  public UUID getId() {
    return id;
  }

  public UUID getProjectId() {
    return projectId;
  }

  public UUID getApprenticeId() {
    return apprenticeId;
  }

  public String getRole() {
    return role;
  }

  public int getAssignmentRate() {
    return assignmentRate;
  }

  public LocalDate getStartDate() {
    return startDate;
  }

  public LocalDate getEndDate() {
    return endDate;
  }

  public AssignmentStatus getStatus() {
    return status;
  }
}
