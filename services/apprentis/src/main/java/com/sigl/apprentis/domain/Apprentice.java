package com.sigl.apprentis.domain;

import jakarta.persistence.CollectionTable;
import jakarta.persistence.Column;
import jakarta.persistence.ElementCollection;
import jakarta.persistence.Entity;
import jakarta.persistence.Id;
import jakarta.persistence.JoinColumn;
import jakarta.persistence.OrderColumn;
import jakarta.persistence.Table;
import java.util.ArrayList;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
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

  /** Keycloak account of the apprentice (sub of the JWT), set when the account is provisioned. */
  @Column(name = "user_id", unique = true)
  private UUID userId;

  /** Longest skill or technology label, and most labels per list (data dictionary: List<String>). */
  public static final int MAX_LABEL_LENGTH = 100;

  public static final int MAX_LABELS = 30;

  @ElementCollection
  @CollectionTable(name = "apprentice_skill", joinColumns = @JoinColumn(name = "apprentice_id"))
  @OrderColumn(name = "position")
  @Column(name = "label", nullable = false, length = MAX_LABEL_LENGTH)
  private List<String> skills = new ArrayList<>();

  @ElementCollection
  @CollectionTable(name = "apprentice_technology", joinColumns = @JoinColumn(name = "apprentice_id"))
  @OrderColumn(name = "position")
  @Column(name = "label", nullable = false, length = MAX_LABEL_LENGTH)
  private List<String> technologies = new ArrayList<>();

  protected Apprentice() {}

  public Apprentice(String name, UUID schoolId, UUID masterId) {
    this.id = UUID.randomUUID();
    this.name = name;
    this.schoolId = schoolId;
    this.masterId = masterId;
  }

  public Apprentice(String name, UUID schoolId, UUID masterId, UUID userId) {
    this(name, schoolId, masterId);
    this.userId = userId;
  }

  /** True when the given Keycloak account is the apprenticeship master of this file (M01). */
  public boolean isSupervisedBy(UUID accountId) {
    return masterId != null && masterId.equals(accountId);
  }

  /** True when the given Keycloak account is the apprentice themselves. */
  public boolean belongsTo(UUID accountId) {
    return userId != null && userId.equals(accountId);
  }

  /**
   * Replaces the skills and/or technologies of the profile (P02); a null list is left unchanged.
   * Labels are trimmed and a label repeated with another case is kept once.
   */
  public void completeProfile(List<String> newSkills, List<String> newTechnologies) {
    if (newSkills == null && newTechnologies == null) {
      throw new InvalidRequestException("Send the skills, the technologies or both");
    }
    List<String> cleanSkills = newSkills == null ? skills : labels(newSkills, "skill");
    List<String> cleanTechnologies =
        newTechnologies == null ? technologies : labels(newTechnologies, "technology");
    replace(skills, cleanSkills);
    replace(technologies, cleanTechnologies);
  }

  private static void replace(List<String> target, List<String> values) {
    if (target != values) {
      target.clear();
      target.addAll(values);
    }
  }

  private static List<String> labels(List<String> values, String kind) {
    Map<String, String> byKey = new LinkedHashMap<>();
    for (String value : values) {
      String label = value == null ? "" : value.strip();
      if (label.isEmpty() || label.length() > MAX_LABEL_LENGTH) {
        throw new InvalidRequestException(
            "Each " + kind + " needs 1 to " + MAX_LABEL_LENGTH + " characters");
      }
      byKey.putIfAbsent(label.toLowerCase(), label);
    }
    if (byKey.size() > MAX_LABELS) {
      throw new InvalidRequestException("At most " + MAX_LABELS + " " + kind + " labels");
    }
    return List.copyOf(byKey.values());
  }

  public List<String> getSkills() {
    return List.copyOf(skills);
  }

  public List<String> getTechnologies() {
    return List.copyOf(technologies);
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
}
