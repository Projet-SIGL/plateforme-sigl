package com.sigl.notifications.application;

import java.util.List;
import java.util.UUID;

/**
 * School contacts are owned by the Apprentis service (/internal/ecoles/{id}/contacts). Only their
 * Keycloak user ids are needed here, as notification recipients.
 */
public interface SchoolContactDirectory {

  List<UUID> contactUserIdsOf(UUID schoolId);
}
