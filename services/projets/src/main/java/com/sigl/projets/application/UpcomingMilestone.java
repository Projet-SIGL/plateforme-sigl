package com.sigl.projets.application;

import java.time.LocalDate;
import java.util.UUID;

/** A milestone due soon and the manager to remind (A05). */
public record UpcomingMilestone(
    UUID milestoneId, UUID projectId, UUID projectManagerId, LocalDate dueDate) {}
