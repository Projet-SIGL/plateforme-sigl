package com.sigl.projets.application;

import java.util.Set;
import java.util.UUID;

/**
 * Who an apprenticeship master supervises (rule R8: a master sees the RESTRICTED projects where one
 * of their apprentices is a team member). The data belongs to the Apprentis service.
 */
public interface ApprenticeDirectory {

  /** The user ids of the apprentices supervised by this master, as stored in team members. */
  Set<UUID> apprenticesSupervisedBy(UUID masterId);
}
