package com.sigl.projets.domain;

import java.time.LocalDate;
import java.util.UUID;

/**
 * Rule R5: a date of the project falls in a school (CLASS) or exam (EXAM) period of an assigned
 * apprentice. It is a warning, never a refusal.
 */
public record ScheduleConflict(UUID apprenticeId, LocalDate date, String calendarEventType) {}
