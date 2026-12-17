package com.sigl.apprentis.domain;

/** A school with the same name exists: the client is told which one, so HR can select it. */
public class SchoolAlreadyExistsException extends AlreadyExistsException {

  private final transient School existing;

  public SchoolAlreadyExistsException(School existing) {
    super("A school named '" + existing.getName() + "' already exists");
    this.existing = existing;
  }

  public School getExisting() {
    return existing;
  }
}
