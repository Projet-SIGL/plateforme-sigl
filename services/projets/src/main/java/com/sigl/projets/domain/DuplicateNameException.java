package com.sigl.projets.domain;

public class DuplicateNameException extends RuntimeException {
  public DuplicateNameException(String message) {
    super(message);
  }
}
