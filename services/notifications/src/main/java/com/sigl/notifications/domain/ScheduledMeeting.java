package com.sigl.notifications.domain;

import java.time.Instant;
import java.util.List;
import java.util.UUID;
import org.springframework.data.annotation.Id;
import org.springframework.data.mongodb.core.index.Indexed;
import org.springframework.data.mongodb.core.mapping.Document;

/** What this service keeps of RéunionPlanifiée to remind the participants the day before (A05). */
@Document("scheduled_meetings")
public class ScheduledMeeting {

  @Id private String meetingId;
  private UUID projectId;
  private List<UUID> participantIds;
  @Indexed private Instant startAt;

  protected ScheduledMeeting() {}

  public ScheduledMeeting(
      String meetingId, UUID projectId, List<UUID> participantIds, Instant startAt) {
    this.meetingId = meetingId;
    this.projectId = projectId;
    this.participantIds = List.copyOf(participantIds);
    this.startAt = startAt;
  }

  public String getMeetingId() {
    return meetingId;
  }

  public UUID getProjectId() {
    return projectId;
  }

  public List<UUID> getParticipantIds() {
    return participantIds;
  }

  public Instant getStartAt() {
    return startAt;
  }
}
