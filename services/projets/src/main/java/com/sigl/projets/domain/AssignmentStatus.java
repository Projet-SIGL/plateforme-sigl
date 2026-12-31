package com.sigl.projets.domain;

/** States of an assignment (glossary: Proposée, Validée, Refusée, Terminée). */
public enum AssignmentStatus {
  PROPOSED,
  VALIDATED,
  REJECTED,
  ENDED;

  /** Decision D04: proposed and validated assignments both count towards the R1 total. */
  public boolean countsTowardsRate() {
    return this == PROPOSED || this == VALIDATED;
  }
}
