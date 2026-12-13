package com.sigl.projets.application;

import com.sigl.projets.domain.ScheduleConflict;
import java.time.LocalDate;
import java.util.List;
import java.util.UUID;

/**
 * Crosses a date of a project with the work-study calendars of the apprentices assigned to it (R5).
 * The real implementation belongs to the schedule conflict module.
 */
public interface ScheduleConflictDetector {

  List<ScheduleConflict> conflictsOn(UUID projectId, LocalDate date);
}
