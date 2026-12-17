package com.sigl.notifications.messaging;

import com.fasterxml.jackson.annotation.JsonProperty;
import java.util.UUID;

/**
 * Payload of FicheSyntheseTransmise. JSON names are those of the event table (Part 2 §4) until they
 * are aligned with the English dictionary; Java names already follow the dictionary.
 */
record SummarySentData(
    @JsonProperty("ficheId") UUID summaryId,
    @JsonProperty("apprentiId") UUID apprenticeId,
    @JsonProperty("ecoleId") UUID schoolId) {}
