package com.sigl.apprentis.domain;

import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.Id;
import jakarta.persistence.Table;
import java.time.LocalDate;
import java.util.UUID;

/** An apprentice file; archived at the end of the contract, never deleted (rules R09, R10). */
@Entity
@Table(name = "apprentice")
public class Apprentice {

  @Id private UUID id;

  @Column(nullable = false)
  private String name;

  @Column(name = "school_id", nullable = false)
  private UUID schoolId;

  @Column(name = "master_id")
  private UUID masterId;

  @Column(nullable = false)
  private boolean archived;

  /** Keycloak account of the apprentice, created with the file (R01). */
  @Column(name = "user_id", unique = true)
  private UUID userId;

  private String email;

  @Column(name = "contract_start_date")
  private LocalDate contractStartDate;

  @Column(name = "contract_end_date")
  private LocalDate contractEndDate;

  @Column(name = "host_department")
  private String hostDepartment;

  protected Apprentice() {}

  public Apprentice(String name, UUID schoolId, UUID masterId) {
    this.id = UUID.randomUUID();
    this.name = name;
    this.schoolId = schoolId;
    this.masterId = masterId;
  }

  /**
   * Story R01: the file of a new apprentice, with the contract and the account created for them.
   * The end of the contract must come after its start (data dictionary).
   */
  public static Apprentice register(
      String name,
      String email,
      LocalDate contractStartDate,
      LocalDate contractEndDate,
      String hostDepartment,
      UUID schoolId,
      UUID masterId,
      UUID userId) {
    checkContract(contractStartDate, contractEndDate);
    Apprentice apprentice = new Apprentice(name, schoolId, masterId);
    apprentice.email = email;
    apprentice.contractStartDate = contractStartDate;
    apprentice.contractEndDate = contractEndDate;
    apprentice.hostDepartment = hostDepartment;
    apprentice.userId = userId;
    return apprentice;
  }

  public static void checkContract(LocalDate start, LocalDate end) {
    if (start == null || end == null || !end.isAfter(start)) {
      throw new InvalidRequestException("The contract must end after it starts");
    }
  }

  /** An apprentice has a single active master at a time: a new one replaces the previous one. */
  public void assignMaster(UUID masterId) {
    checkMasterCanChange();
    this.masterId = masterId;
  }

  public void checkMasterCanChange() {
    if (archived) {
      throw new IllegalTransitionException("An archived apprentice file cannot change master");
    }
  }

  public UUID getId() {
    return id;
  }

  public String getName() {
    return name;
  }

  public UUID getSchoolId() {
    return schoolId;
  }

  public UUID getMasterId() {
    return masterId;
  }

  public boolean isArchived() {
    return archived;
  }

  public UUID getUserId() {
    return userId;
  }

  public String getEmail() {
    return email;
  }

  public LocalDate getContractStartDate() {
    return contractStartDate;
  }

  public LocalDate getContractEndDate() {
    return contractEndDate;
  }

  public String getHostDepartment() {
    return hostDepartment;
  }
}
