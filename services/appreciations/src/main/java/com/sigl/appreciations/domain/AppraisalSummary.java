package com.sigl.appreciations.domain;

import jakarta.persistence.CollectionTable;
import jakarta.persistence.Column;
import jakarta.persistence.ElementCollection;
import jakarta.persistence.Entity;
import jakarta.persistence.Id;
import jakarta.persistence.JoinColumn;
import jakarta.persistence.Table;
import java.util.HashSet;
import java.util.Set;
import java.util.UUID;

/**
 * Summary sheet for the school, kept as a PDF. It is generated, then validated by the master
 * (validatedByMaster), then transmitted by HR (sentToSchool): no state enum, as decided on 14/12.
 */
@Entity
@Table(name = "appraisal_summary")
public class AppraisalSummary {

  @Id private UUID id;

  @Column(name = "apprentice_id", nullable = false)
  private UUID apprenticeId;

  @Column(nullable = false)
  private String period;

  @Column(name = "generated_by", nullable = false)
  private UUID generatedBy;

  @Column(name = "validated_by_master", nullable = false)
  private boolean validatedByMaster;

  @Column(name = "sent_to_school", nullable = false)
  private boolean sentToSchool;

  @Column(nullable = false)
  private byte[] pdf;

  @ElementCollection
  @CollectionTable(name = "appraisal_summary_item", joinColumns = @JoinColumn(name = "summary_id"))
  @Column(name = "appraisal_id")
  private Set<UUID> appraisalIds = new HashSet<>();

  protected AppraisalSummary() {}

  /** Generated from at least one submitted appraisal; neither validated nor sent. */
  public static AppraisalSummary generate(
      UUID apprenticeId,
      String period,
      UUID generatedBy,
      Set<UUID> submittedAppraisalIds,
      byte[] pdf) {
    if (submittedAppraisalIds.isEmpty()) {
      throw new IllegalTransitionException("No submitted appraisal for this apprentice and period");
    }
    AppraisalSummary summary = new AppraisalSummary();
    summary.id = UUID.randomUUID();
    summary.apprenticeId = apprenticeId;
    summary.period = period;
    summary.generatedBy = generatedBy;
    summary.pdf = pdf.clone();
    summary.appraisalIds.addAll(submittedAppraisalIds);
    return summary;
  }

  /** Only the apprentice's assigned master validates, once. */
  public void validate(UUID actorId, UUID assignedMasterId) {
    if (!actorId.equals(assignedMasterId)) {
      throw new ForbiddenActionException("Only the master assigned to the apprentice can validate");
    }
    if (validatedByMaster) {
      throw new IllegalTransitionException("The summary is already validated");
    }
    validatedByMaster = true;
  }

  /** Rule R9: a summary is transmitted to the school only once the master has validated it. */
  public void markSent() {
    if (!validatedByMaster) {
      throw new IllegalTransitionException("The master has not validated the summary yet");
    }
    if (sentToSchool) {
      throw new IllegalTransitionException("The summary is already transmitted");
    }
    sentToSchool = true;
  }

  public UUID getId() {
    return id;
  }

  public UUID getApprenticeId() {
    return apprenticeId;
  }

  public String getPeriod() {
    return period;
  }

  public boolean isValidatedByMaster() {
    return validatedByMaster;
  }

  public boolean isSentToSchool() {
    return sentToSchool;
  }

  public byte[] getPdf() {
    return pdf.clone();
  }

  public Set<UUID> getAppraisalIds() {
    return Set.copyOf(appraisalIds);
  }
}
