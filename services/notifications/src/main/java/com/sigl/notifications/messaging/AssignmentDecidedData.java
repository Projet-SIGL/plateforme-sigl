package com.sigl.notifications.messaging;

import com.fasterxml.jackson.annotation.JsonProperty;
import java.time.LocalDate;
import java.util.UUID;

/** Payload of AffectationDécidée, limited to the fields used here (event table, Part 2 §4). */
record AssignmentDecidedData(
    @JsonProperty("affectationId") UUID assignmentId,
    @JsonProperty("chefProjetId") UUID projectManagerId,
    @JsonProperty("apprentiId") UUID apprenticeId,
    @JsonProperty("decision") Decision decision,
    @JsonProperty("dateFin") LocalDate endDate) {

  /** Values of AssignmentStatus after a decision (data dictionary). */
  enum Decision {
    VALIDATED,
    REJECTED
  }
}
