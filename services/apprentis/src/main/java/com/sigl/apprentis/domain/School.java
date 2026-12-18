package com.sigl.apprentis.domain;

import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.Id;
import jakarta.persistence.Table;
import java.util.UUID;

/** The school where an apprentice follows their training (glossary: École). */
@Entity
@Table(name = "school")
public class School {

  @Id private UUID id;

  @Column(nullable = false, length = 200)
  private String name;

  @Column(nullable = false, length = 255)
  private String address;

  protected School() {}

  public School(String name, String address) {
    this.id = UUID.randomUUID();
    this.name = name;
    this.address = address;
  }

  public UUID getId() {
    return id;
  }

  public String getName() {
    return name;
  }

  public String getAddress() {
    return address;
  }
}
