package com.sigl.appreciations.application;

import java.util.List;
import java.util.UUID;

/** Renders the summary sheet. The content is criteria, levels and periods, never project data. */
public interface SummaryDocumentWriter {

  record Line(String criterion, int score, int maxScore, String period) {}

  record Sheet(UUID apprenticeId, String period, List<Line> lines) {}

  byte[] write(Sheet sheet);
}
