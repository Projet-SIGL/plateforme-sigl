package com.sigl.notifications.messaging;

import java.time.Instant;

/**
 * Common envelope of every broker event (Part 2 §4, "Enveloppe commune proposée"). {@code eventId}
 * is the deduplication key; it is a string because some producers derive it (e.g. jalonId + date).
 */
record EventEnvelope<T>(
    String eventId,
    String eventType,
    int schemaVersion,
    Instant occurredAt,
    String producer,
    String correlationId,
    T data) {}
