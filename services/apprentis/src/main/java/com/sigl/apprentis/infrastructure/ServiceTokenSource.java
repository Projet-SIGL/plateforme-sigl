package com.sigl.apprentis.infrastructure;

/** Access token of this service's Keycloak service account. */
interface ServiceTokenSource {

  String token();

  /** Forgets a cached token that Keycloak no longer accepts, so the next call gets a new one. */
  void invalidate();
}
