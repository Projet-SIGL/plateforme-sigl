package com.sigl.apprentis.infrastructure;

/** Access token of this service's Keycloak service account. */
@FunctionalInterface
interface ServiceTokenSource {

  String token();
}
