package com.sigl.projets.application;

import java.util.Set;
import java.util.UUID;
import org.springframework.stereotype.Component;

/**
 * Stand-in until the Apprentis service exposes an internal route: no master supervises anyone, so
 * a master sees RESTRICTED projects only as a team member. The real client replaces this class
 * (delete it, do not keep two beans).
 */
@Component
class NoApprenticeDirectory implements ApprenticeDirectory {

  @Override
  public Set<UUID> apprenticesSupervisedBy(UUID masterId) {
    return Set.of();
  }
}
