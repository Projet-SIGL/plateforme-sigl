package com.sigl.notifications.infrastructure;

/** Access token of this service's Keycloak service account, used for /internal/** calls. */
@FunctionalInterface
interface ServiceTokenSource {

  String token();
}
