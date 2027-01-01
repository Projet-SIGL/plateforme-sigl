package com.sigl.notifications.domain;

/** Where the e-mail of a notification stands, so that a redelivered event never sends it twice. */
public enum EmailStatus {
  NOT_REQUESTED,
  PENDING,
  SENT,
  /** The account is disabled, deleted or has no address: there is nobody to write to. */
  NO_ADDRESS
}
