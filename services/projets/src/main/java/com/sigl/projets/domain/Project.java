package com.sigl.projets.domain;

import jakarta.persistence.CollectionTable;
import jakarta.persistence.Column;
import jakarta.persistence.ElementCollection;
import jakarta.persistence.Entity;
import jakarta.persistence.EnumType;
import jakarta.persistence.Enumerated;
import jakarta.persistence.Id;
import jakarta.persistence.JoinColumn;
import jakarta.persistence.Table;
import java.time.LocalDate;
import java.util.HashSet;
import java.util.Set;
import java.util.UUID;

@Entity
@Table(name = "project")
public class Project {

  @Id private UUID id;

  @Column(name = "manager_id", nullable = false)
  private UUID managerId;

  @Column(nullable = false)
  private String name;

  @Enumerated(EnumType.STRING)
  @Column(nullable = false)
  private ProjectStatus status;

  @Column(nullable = false)
  private String description;

  @Column(nullable = false)
  private String client;

  @Column(name = "start_date", nullable = false)
  private LocalDate startDate;

  @Column(name = "end_date", nullable = false)
  private LocalDate endDate;

  @Enumerated(EnumType.STRING)
  @Column(name = "visibility_level", nullable = false)
  private VisibilityLevel visibilityLevel;

  /** Rule R8: who may see a CONFIDENTIAL project besides its manager (granted by story A06). */
  @ElementCollection
  @CollectionTable(name = "project_authorized_user", joinColumns = @JoinColumn(name = "project_id"))
  @Column(name = "user_id")
  private Set<UUID> authorizedUserIds = new HashSet<>();

  protected Project() {}

  public Project(UUID managerId, String name) {
    this.id = UUID.randomUUID();
    this.managerId = managerId;
    this.name = name;
    this.status = ProjectStatus.DRAFT;
  }

  /** Story C01: a new project starts as a draft, managed by the project manager who creates it. */
  public static Project create(
      UUID managerId,
      String name,
      String description,
      String client,
      LocalDate startDate,
      LocalDate endDate,
      VisibilityLevel visibilityLevel) {
    if (isBlank(name) || isBlank(description) || isBlank(client)) {
      throw new InvalidRequestException("Name, description and client are required");
    }
    if (startDate == null || endDate == null || visibilityLevel == null) {
      throw new InvalidRequestException("Start date, end date and visibility level are required");
    }
    if (endDate.isBefore(startDate)) {
      throw new InvalidRequestException("The end date cannot be before the start date");
    }
    Project project = new Project(managerId, name.trim());
    project.description = description.trim();
    project.client = client.trim();
    project.startDate = startDate;
    project.endDate = endDate;
    project.visibilityLevel = visibilityLevel;
    return project;
  }

  private static boolean isBlank(String value) {
    return value == null || value.isBlank();
  }

  /** A closed or archived project keeps its history: its teams can no longer change. */
  public boolean isFrozen() {
    return status == ProjectStatus.CLOSED || status == ProjectStatus.ARCHIVED;
  }

  /** Rule R2: the project period includes both its start and end dates. */
  public boolean covers(LocalDate date) {
    return !date.isBefore(startDate) && !date.isAfter(endDate);
  }

  public boolean isManagedBy(UUID userId) {
    return managerId.equals(userId);
  }

  public UUID getId() {
    return id;
  }

  public UUID getManagerId() {
    return managerId;
  }

  public String getName() {
    return name;
  }

  public ProjectStatus getStatus() {
    return status;
  }

  public String getDescription() {
    return description;
  }

  public String getClient() {
    return client;
  }

  public LocalDate getStartDate() {
    return startDate;
  }

  public LocalDate getEndDate() {
    return endDate;
  }

  public VisibilityLevel getVisibilityLevel() {
    return visibilityLevel;
  }
}
