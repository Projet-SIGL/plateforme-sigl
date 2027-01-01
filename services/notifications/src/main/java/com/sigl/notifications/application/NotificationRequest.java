package com.sigl.notifications.application;

import com.sigl.notifications.domain.NotificationCategory;
import java.util.Collection;
import java.util.UUID;

/**
 * What to tell to whom.
 *
 * @param eventId deduplication key: a recipient is notified once per key. Usually the id of the
 *     broker event; a scheduled reminder may build its own.
 * @param recipientIds Keycloak user ids
 * @param link path of the page concerned in the client
 */
public record NotificationRequest(
    NotificationCategory category,
    String eventId,
    String eventType,
    Collection<UUID> recipientIds,
    String message,
    String link) {}
