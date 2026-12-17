package com.sigl.projets.application;

import com.sigl.projets.domain.ScheduleConflict;
import java.time.LocalDate;
import java.util.List;
import java.util.UUID;
import org.springframework.stereotype.Component;

/**
 * Stand-in until assignments and the schedule conflict module exist: it finds no conflict. The
 * real detector replaces this class (delete it, do not keep two beans).
 */
@Component
class NoScheduleConflictDetector implements ScheduleConflictDetector {

  @Override
  public List<ScheduleConflict> conflictsOn(UUID projectId, LocalDate date) {
    return List.of();
  }
}
