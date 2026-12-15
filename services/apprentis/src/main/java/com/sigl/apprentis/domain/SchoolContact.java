package com.sigl.apprentis.domain;

import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.EnumType;
import jakarta.persistence.Enumerated;
import jakarta.persistence.Id;
import jakarta.persistence.Table;
import java.util.UUID;

/** A person of a school that follows apprentices. */
@Entity
@Table(name = "school_contact")
public class SchoolContact {

  @Id private UUID id;

  @Column(name = "school_id", nullable = false)
  private UUID schoolId;

  /** Keycloak account of the contact (role SCHOOL), the one notifications are sent to. */
  @Column(name = "user_id", nullable = false, unique = true)
  private UUID userId;

  @Enumerated(EnumType.STRING)
  @Column(nullable = false)
  private ContactPosition position;

  @Column(nullable = false)
  private String name;

  @Column(nullable = false)
  private String email;

  private String phone;

  protected SchoolContact() {}

  public SchoolContact(
      UUID schoolId,
      UUID userId,
      ContactPosition position,
      String name,
      String email,
      String phone) {
    if (userId == null) {
      throw new InvalidRequestException("The contact account is required");
    }
    if (position == null) {
      throw new InvalidRequestException("The contact position is required");
    }
    this.id = UUID.randomUUID();
    this.schoolId = schoolId;
    this.userId = userId;
    this.position = position;
    update(name, email, phone);
  }

  public void update(String name, String email, String phone) {
    if (name == null || name.isBlank()) {
      throw new InvalidRequestException("The contact name is required");
    }
    if (email == null || !email.matches("[^@\\s]+@[^@\\s]+\\.[^@\\s]+")) {
      throw new InvalidRequestException("The contact email is invalid");
    }
    this.name = name.trim();
    this.email = email.trim();
    this.phone = phone;
  }

  public UUID getId() {
    return id;
  }

  public UUID getSchoolId() {
    return schoolId;
  }

  public UUID getUserId() {
    return userId;
  }

  public ContactPosition getPosition() {
    return position;
  }

  public String getName() {
    return name;
  }

  public String getEmail() {
    return email;
  }

  public String getPhone() {
    return phone;
  }
}
