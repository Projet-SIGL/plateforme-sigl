package com.sigl.notifications.messaging;

import com.fasterxml.jackson.annotation.JsonProperty;
import java.time.LocalDate;
import java.util.UUID;

/** Payload of JalonProche, with the JSON names of the event table (Part 2 §4). */
record UpcomingMilestoneData(
    @JsonProperty("jalonId") UUID milestoneId,
    @JsonProperty("projetId") UUID projectId,
    @JsonProperty("chefProjetId") UUID projectManagerId,
    @JsonProperty("echeance") LocalDate dueDate) {}
