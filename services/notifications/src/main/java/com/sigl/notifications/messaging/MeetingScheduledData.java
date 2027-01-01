package com.sigl.notifications.messaging;

import com.fasterxml.jackson.annotation.JsonProperty;
import java.time.Instant;
import java.util.List;
import java.util.UUID;

/**
 * Payload of RéunionPlanifiée, with the JSON names of the event table (Part 2 §4). Participants are
 * Keycloak user ids, like the members of a team.
 */
record MeetingScheduledData(
    @JsonProperty("reunionId") String meetingId,
    @JsonProperty("projetId") UUID projectId,
    @JsonProperty("participants") List<UUID> participantIds,
    @JsonProperty("debut") Instant startAt,
    @JsonProperty("fin") Instant endAt) {}
