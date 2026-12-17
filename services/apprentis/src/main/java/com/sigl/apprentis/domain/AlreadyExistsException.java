package com.sigl.apprentis.domain;

/** The resource to create already exists (answered with 409). */
public class AlreadyExistsException extends RuntimeException {
  public AlreadyExistsException(String message) {
    super(message);
  }
}
