package com.sigl.notifications.messaging;

/** Routing keys this service binds on the {@code sigl.events} exchange (Part 2 §4). */
final class RoutingKeys {

  static final String SUMMARY_SENT = "fiche-synthese.transmise";

  private RoutingKeys() {}
}
