package com.sigl.apprentis.infrastructure;

/** Access token of this service's Keycloak service account. */
interface ServiceTokenSource {

  String token();

  /**
   * Forgets the cached token if it is still the one Keycloak refused, so the next call gets a
   * new one. Parallel calls that failed with the same token thus cause a single new grant.
   */
  void invalidate(String refusedToken);
}
