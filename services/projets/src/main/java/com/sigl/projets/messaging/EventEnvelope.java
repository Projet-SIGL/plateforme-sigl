package com.sigl.projets.messaging;

import java.time.Instant;

/** Common envelope of every broker event (Part 2 §4). {@code eventId} is the deduplication key. */
record EventEnvelope<T>(
    String eventId,
    String eventType,
    int schemaVersion,
    Instant occurredAt,
    String producer,
    String correlationId,
    T data) {}
