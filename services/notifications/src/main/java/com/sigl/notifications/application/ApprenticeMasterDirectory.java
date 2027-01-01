package com.sigl.notifications.application;

import java.util.UUID;

/** The master of an apprentice is owned by the Apprentis service (/internal/apprentis/{id}/references). */
public interface ApprenticeMasterDirectory {

  /** Returns the Keycloak user id of the apprenticeship master. */
  UUID masterUserIdOf(UUID apprenticeId);
}
