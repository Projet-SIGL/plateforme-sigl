package com.sigl.appreciations.application;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.never;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

import com.sigl.appreciations.application.ApprenticeReferencePort.References;
import com.sigl.appreciations.application.SummaryDocumentWriter.Sheet;
import com.sigl.appreciations.application.SummaryService.Reader;
import com.sigl.appreciations.application.SummaryService.ReaderRole;
import com.sigl.appreciations.domain.Appraisal;
import com.sigl.appreciations.domain.AppraisalStatus;
import com.sigl.appreciations.domain.AppraisalSummary;
import com.sigl.appreciations.domain.Criterion;
import com.sigl.appreciations.domain.ForbiddenActionException;
import com.sigl.appreciations.domain.IllegalTransitionException;
import com.sigl.appreciations.domain.NotFoundException;
import com.sigl.appreciations.infrastructure.AppraisalRepository;
import com.sigl.appreciations.infrastructure.CriterionRepository;
import com.sigl.appreciations.infrastructure.SummaryRepository;
import java.lang.reflect.Field;
import java.util.List;
import java.util.Map;
import java.util.Optional;
import java.util.Set;
import java.util.UUID;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.ArgumentCaptor;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;
import org.mockito.junit.jupiter.MockitoSettings;
import org.mockito.quality.Strictness;

@ExtendWith(MockitoExtension.class)
@MockitoSettings(strictness = Strictness.LENIENT)
class SummaryServiceTest {

  @Mock SummaryRepository summaries;
  @Mock AppraisalRepository appraisals;
  @Mock CriterionRepository criteria;
  @Mock ApprenticeReferencePort references;
  @Mock SummaryEventPublisher events;
  @Mock SummaryDocumentWriter writer;

  private SummaryService service;
  private final UUID hr = UUID.randomUUID();
  private final UUID master = UUID.randomUUID();
  private final UUID school = UUID.randomUUID();
  private final UUID apprentice = UUID.randomUUID();
  private final UUID project = UUID.randomUUID();
  private final Criterion criterion = new Criterion(UUID.randomUUID(), "Teamwork", 5);

  @BeforeEach
  void setUp() {
    service = new SummaryService(summaries, appraisals, criteria, references, events, writer);
    when(references.referencesOf(apprentice)).thenReturn(new References(master, school));
    when(summaries.save(any(AppraisalSummary.class))).thenAnswer(i -> i.getArgument(0));
    when(criteria.findAll()).thenReturn(List.of(criterion));
    when(writer.write(any())).thenReturn(new byte[] {1, 2, 3});
  }

  private Appraisal submittedAppraisal() {
    UUID author = UUID.randomUUID();
    Appraisal appraisal = Appraisal.draft(apprentice, project, author, "2030-S1");
    appraisal.replaceScores(Map.of(criterion.getId(), 4));
    appraisal.submit(author, Map.of(criterion.getId(), criterion));
    return appraisal;
  }

  private void submitted(Appraisal... list) {
    when(appraisals.findByApprenticeIdAndPeriodAndStatus(
            apprentice, "2030-S1", AppraisalStatus.SUBMITTED))
        .thenReturn(List.of(list));
  }

  @Test
  void generatesAPdfFromSubmittedAppraisalsAndPublishesAnEvent() {
    Appraisal appraisal = submittedAppraisal();
    submitted(appraisal);

    AppraisalSummary summary = service.generate(hr, apprentice, "2030-S1");

    assertThat(summary.getAppraisalIds()).containsExactly(appraisal.getId());
    assertThat(summary.getPdf()).containsExactly(1, 2, 3);
    assertThat(summary.isValidatedByMaster()).isFalse();
    assertThat(summary.isSentToSchool()).isFalse();
    verify(events).summaryGenerated(summary.getId(), apprentice);
  }

  @Test
  void theSheetCarriesCriteriaLevelsAndPeriodsButNoProject() {
    submitted(submittedAppraisal());

    service.generate(hr, apprentice, "2030-S1");

    ArgumentCaptor<Sheet> sheet = ArgumentCaptor.forClass(Sheet.class);
    verify(writer).write(sheet.capture());
    assertThat(sheet.getValue().lines())
        .singleElement()
        .satisfies(
            line -> {
              assertThat(line.criterion()).isEqualTo("Teamwork");
              assertThat(line.score()).isEqualTo(4);
              assertThat(line.maxScore()).isEqualTo(5);
              assertThat(line.period()).isEqualTo("2030-S1");
            });
    assertThat(sheet.getValue().toString()).doesNotContain(project.toString());
  }

  @Test
  void refusesToGenerateWithoutSubmittedAppraisal() {
    submitted();

    assertThatThrownBy(() -> service.generate(hr, apprentice, "2030-S1"))
        .isInstanceOf(IllegalTransitionException.class);
    verify(events, never()).summaryGenerated(any(), any());
    verify(writer, never()).write(any());
  }

  private AppraisalSummary stored(boolean validated) throws Exception {
    return stored(validated, Set.of(UUID.randomUUID()));
  }

  private AppraisalSummary stored(boolean validated, Set<UUID> appraisalIds) throws Exception {
    AppraisalSummary summary =
        AppraisalSummary.generate(apprentice, "2030-S1", hr, appraisalIds, new byte[] {1});
    if (validated) {
      Field field = AppraisalSummary.class.getDeclaredField("validatedByMaster");
      field.setAccessible(true);
      field.set(summary, true);
    }
    when(summaries.findById(summary.getId())).thenReturn(Optional.of(summary));
    return summary;
  }

  @Test
  void transmissionNeedsTheMastersValidation() throws Exception {
    AppraisalSummary summary = stored(false);

    assertThatThrownBy(() -> service.transmit(summary.getId()))
        .isInstanceOf(IllegalTransitionException.class);
    assertThat(summary.isSentToSchool()).isFalse();
    verify(events, never()).summaryTransmitted(any(), any(), any());
  }

  @Test
  void transmissionPublishesTheEventWithTheSchool() throws Exception {
    AppraisalSummary summary = stored(true);

    service.transmit(summary.getId());

    assertThat(summary.isSentToSchool()).isTrue();
    verify(events).summaryTransmitted(summary.getId(), apprentice, school);
  }

  @Test
  void transmittingAnUnknownSummaryIsNotFound() {
    UUID id = UUID.randomUUID();
    when(summaries.findById(id)).thenReturn(Optional.empty());

    assertThatThrownBy(() -> service.transmit(id)).isInstanceOf(NotFoundException.class);
  }

  @Test
  void masterValidationCascadesToTheAppraisals() throws Exception {
    Appraisal appraisal = submittedAppraisal();
    AppraisalSummary summary = stored(false, Set.of(appraisal.getId()));
    when(appraisals.findAllById(summary.getAppraisalIds())).thenReturn(List.of(appraisal));

    service.validate(master, summary.getId());

    assertThat(summary.isValidatedByMaster()).isTrue();
    assertThat(appraisal.getStatus()).isEqualTo(AppraisalStatus.VALIDATED);
  }

  @Test
  void anotherMasterCannotValidate() throws Exception {
    AppraisalSummary summary = stored(false);

    assertThatThrownBy(() -> service.validate(UUID.randomUUID(), summary.getId()))
        .isInstanceOf(ForbiddenActionException.class);
    assertThat(summary.isValidatedByMaster()).isFalse();
  }

  @Test
  void validatingTwiceIsAConflict() throws Exception {
    AppraisalSummary summary = stored(true);

    assertThatThrownBy(() -> service.validate(master, summary.getId()))
        .isInstanceOf(IllegalTransitionException.class);
  }

  private void transmitted(AppraisalSummary summary) throws Exception {
    Field field = AppraisalSummary.class.getDeclaredField("sentToSchool");
    field.setAccessible(true);
    field.set(summary, true);
  }

  @Test
  void hrReadsAtAnyTime() throws Exception {
    AppraisalSummary summary = stored(false);

    assertThat(service.read(new Reader(hr, ReaderRole.HR, null), summary.getId())).isSameAs(summary);
  }

  @Test
  void onlyTheAssignedMasterReads() throws Exception {
    AppraisalSummary summary = stored(false);

    assertThat(service.read(new Reader(master, ReaderRole.MASTER, null), summary.getId()))
        .isSameAs(summary);
    assertThatThrownBy(
            () -> service.read(new Reader(UUID.randomUUID(), ReaderRole.MASTER, null), summary.getId()))
        .isInstanceOf(ForbiddenActionException.class);
  }

  @Test
  void theApprenticeReadsOnlyHisOwnValidatedSummary() throws Exception {
    AppraisalSummary pending = stored(false);
    AppraisalSummary validated = stored(true);

    assertThatThrownBy(
            () -> service.read(new Reader(apprentice, ReaderRole.APPRENTICE, null), pending.getId()))
        .isInstanceOf(ForbiddenActionException.class);
    assertThat(service.read(new Reader(apprentice, ReaderRole.APPRENTICE, null), validated.getId()))
        .isSameAs(validated);
    assertThatThrownBy(
            () ->
                service.read(
                    new Reader(UUID.randomUUID(), ReaderRole.APPRENTICE, null), validated.getId()))
        .isInstanceOf(ForbiddenActionException.class);
  }

  @Test
  void theSchoolReadsOnlyAfterTransmissionAndOnlyItsOwnApprentice() throws Exception {
    AppraisalSummary summary = stored(true);
    Reader own = new Reader(UUID.randomUUID(), ReaderRole.SCHOOL, school);

    assertThatThrownBy(() -> service.read(own, summary.getId()))
        .isInstanceOf(ForbiddenActionException.class);

    transmitted(summary);
    assertThat(service.read(own, summary.getId())).isSameAs(summary);
    assertThatThrownBy(
            () ->
                service.read(
                    new Reader(UUID.randomUUID(), ReaderRole.SCHOOL, UUID.randomUUID()),
                    summary.getId()))
        .isInstanceOf(ForbiddenActionException.class);
    assertThatThrownBy(
            () -> service.read(new Reader(UUID.randomUUID(), ReaderRole.SCHOOL, null), summary.getId()))
        .isInstanceOf(ForbiddenActionException.class);
  }

  @Test
  void listingKeepsOnlyWhatTheReaderMayRead() throws Exception {
    AppraisalSummary pending = stored(false);
    AppraisalSummary validated = stored(true);
    when(summaries.findByApprenticeId(apprentice)).thenReturn(List.of(pending, validated));

    assertThat(service.listFor(new Reader(apprentice, ReaderRole.APPRENTICE, null), apprentice))
        .containsExactly(validated);
    assertThat(service.listFor(new Reader(hr, ReaderRole.HR, null), apprentice))
        .containsExactly(pending, validated);
  }

  @Test
  void readingAnUnknownSummaryIsNotFound() {
    UUID id = UUID.randomUUID();
    when(summaries.findById(id)).thenReturn(Optional.empty());

    assertThatThrownBy(() -> service.read(new Reader(hr, ReaderRole.HR, null), id))
        .isInstanceOf(NotFoundException.class);
  }
}
