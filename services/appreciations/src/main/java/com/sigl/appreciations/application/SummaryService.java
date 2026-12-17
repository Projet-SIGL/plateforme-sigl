package com.sigl.appreciations.application;

import com.sigl.appreciations.application.ApprenticeReferencePort.References;
import com.sigl.appreciations.application.SummaryDocumentWriter.Line;
import com.sigl.appreciations.application.SummaryDocumentWriter.Sheet;
import com.sigl.appreciations.domain.Appraisal;
import com.sigl.appreciations.domain.AppraisalStatus;
import com.sigl.appreciations.domain.AppraisalSummary;
import com.sigl.appreciations.domain.Criterion;
import com.sigl.appreciations.domain.NotFoundException;
import com.sigl.appreciations.infrastructure.AppraisalRepository;
import com.sigl.appreciations.infrastructure.CriterionRepository;
import com.sigl.appreciations.infrastructure.SummaryRepository;
import java.util.Comparator;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.Set;
import java.util.UUID;
import java.util.stream.Collectors;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

@Service
public class SummaryService {

  private final SummaryRepository summaries;
  private final AppraisalRepository appraisals;
  private final CriterionRepository criteria;
  private final ApprenticeReferencePort references;
  private final SummaryEventPublisher events;
  private final SummaryDocumentWriter writer;

  public SummaryService(
      SummaryRepository summaries,
      AppraisalRepository appraisals,
      CriterionRepository criteria,
      ApprenticeReferencePort references,
      SummaryEventPublisher events,
      SummaryDocumentWriter writer) {
    this.summaries = summaries;
    this.appraisals = appraisals;
    this.criteria = criteria;
    this.references = references;
    this.events = events;
    this.writer = writer;
  }

  @Transactional
  public AppraisalSummary generate(UUID actorId, UUID apprenticeId, String period) {
    List<Appraisal> submitted =
        appraisals.findByApprenticeIdAndPeriodAndStatus(
            apprenticeId, period, AppraisalStatus.SUBMITTED);
    Set<UUID> ids = submitted.stream().map(Appraisal::getId).collect(Collectors.toSet());
    byte[] pdf = submitted.isEmpty() ? new byte[0] : writer.write(sheetOf(apprenticeId, period, submitted));
    AppraisalSummary summary = AppraisalSummary.generate(apprenticeId, period, actorId, ids, pdf);
    summaries.save(summary);
    events.summaryGenerated(summary.getId(), apprenticeId);
    return summary;
  }

  /** Master validation: the summary is flagged and its appraisals become VALIDATED (D02). */
  @Transactional
  public AppraisalSummary validate(UUID masterId, UUID summaryId) {
    AppraisalSummary summary =
        summaries.findById(summaryId).orElseThrow(() -> new NotFoundException("Summary not found"));
    summary.validate(masterId, references.referencesOf(summary.getApprenticeId()).masterId());
    appraisals.findAllById(summary.getAppraisalIds()).forEach(Appraisal::validate);
    return summary;
  }

  @Transactional
  public AppraisalSummary transmit(UUID summaryId) {
    AppraisalSummary summary =
        summaries.findById(summaryId).orElseThrow(() -> new NotFoundException("Summary not found"));
    References refs = references.referencesOf(summary.getApprenticeId());
    summary.markSent();
    events.summaryTransmitted(summary.getId(), summary.getApprenticeId(), refs.schoolId());
    return summary;
  }

  /** Criteria, levels and periods only: the project of an appraisal never reaches the sheet. */
  private Sheet sheetOf(UUID apprenticeId, String period, List<Appraisal> submitted) {
    Map<UUID, Criterion> byId = new HashMap<>();
    criteria.findAll().forEach(c -> byId.put(c.getId(), c));
    List<Line> lines =
        submitted.stream()
            .flatMap(a -> a.getScores().entrySet().stream().map(e -> lineOf(byId, e, a.getPeriod())))
            .sorted(Comparator.comparing(Line::criterion))
            .toList();
    return new Sheet(apprenticeId, period, lines);
  }

  private static Line lineOf(Map<UUID, Criterion> byId, Map.Entry<UUID, Integer> score, String period) {
    Criterion criterion = byId.get(score.getKey());
    return criterion == null
        ? new Line("Unknown criterion", score.getValue(), score.getValue(), period)
        : new Line(criterion.getLabel(), score.getValue(), criterion.getMaxScore(), period);
  }
}
