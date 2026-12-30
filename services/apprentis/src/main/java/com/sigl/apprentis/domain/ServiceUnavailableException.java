package com.sigl.apprentis.domain;

/** A system this service depends on did not answer; the caller may retry later. */
public class ServiceUnavailableException extends RuntimeException {

  public ServiceUnavailableException(String message, Throwable cause) {
    super(message, cause);
  }
}
