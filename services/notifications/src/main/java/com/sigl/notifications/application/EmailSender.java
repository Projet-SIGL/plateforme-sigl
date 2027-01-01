package com.sigl.notifications.application;

public interface EmailSender {

  /**
   * @param link path of the page concerned in the client
   */
  void send(String address, String message, String link);
}
