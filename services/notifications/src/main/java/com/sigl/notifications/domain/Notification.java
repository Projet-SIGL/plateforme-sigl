package com.sigl.notifications.domain;

import java.time.Instant;
import java.util.UUID;
import org.springframework.data.annotation.Id;
import org.springframework.data.mongodb.core.index.CompoundIndex;
import org.springframework.data.mongodb.core.mapping.Document;

/**
 * A message shown to one user because a broker event concerns them. The unique (eventId,
 * recipientId) index is what guarantees one notification per recipient when the broker redelivers
 * the same event (RT-16), even if two deliveries are processed at the same time.
 */
@Document("notifications")
@CompoundIndex(name = "event_recipient", def = "{'eventId': 1, 'recipientId': 1}", unique = true)
@CompoundIndex(name = "recipient_latest", def = "{'recipientId': 1, 'createdAt': -1}")
public class Notification {

  @Id private String id;
  private UUID recipientId;
  private String eventId;
  private String eventType;
  private String message;
  private String link;
  private boolean read;
  private Instant createdAt;

  /** False when the user only wants the e-mail: the document then only prevents duplicates. */
  private boolean inPlatform;

  private EmailStatus emailStatus;

  protected Notification() {}

  public Notification(
      UUID recipientId,
      String eventId,
      String eventType,
      String message,
      String link,
      Instant createdAt,
      ChannelChoice channels) {
    this.recipientId = recipientId;
    this.eventId = eventId;
    this.eventType = eventType;
    this.message = message;
    this.link = link;
    this.read = false;
    this.createdAt = createdAt;
    this.inPlatform = channels.inPlatform();
    this.emailStatus = channels.email() ? EmailStatus.PENDING : EmailStatus.NOT_REQUESTED;
  }

  public String getId() {
    return id;
  }

  public UUID getRecipientId() {
    return recipientId;
  }

  public String getEventId() {
    return eventId;
  }

  public String getEventType() {
    return eventType;
  }

  public String getMessage() {
    return message;
  }

  public String getLink() {
    return link;
  }

  public boolean isRead() {
    return read;
  }

  public void markRead() {
    this.read = true;
  }

  public Instant getCreatedAt() {
    return createdAt;
  }

  public boolean isInPlatform() {
    return inPlatform;
  }

  public EmailStatus getEmailStatus() {
    return emailStatus;
  }
}
