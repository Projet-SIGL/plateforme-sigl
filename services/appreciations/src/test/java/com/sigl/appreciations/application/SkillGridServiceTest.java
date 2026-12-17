package com.sigl.appreciations.application;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.never;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

import com.sigl.appreciations.application.SkillGridService.CriterionDraft;
import com.sigl.appreciations.domain.Appraisal;
import com.sigl.appreciations.domain.Criterion;
import com.sigl.appreciations.domain.InvalidAppraisalException;
import com.sigl.appreciations.infrastructure.CriterionRepository;
import java.util.List;
import java.util.Map;
import java.util.UUID;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;
import org.mockito.junit.jupiter.MockitoSettings;
import org.mockito.quality.Strictness;

@ExtendWith(MockitoExtension.class)
@MockitoSettings(strictness = Strictness.LENIENT)
class SkillGridServiceTest {

  @Mock CriterionRepository criteria;

  private SkillGridService service;

  @BeforeEach
  void setUp() {
    service = new SkillGridService(criteria);
    when(criteria.saveAll(any())).thenAnswer(i -> i.getArgument(0));
  }

  @Test
  void definesTheGridAndDeactivatesTheOldOne() {
    Criterion old = new Criterion(UUID.randomUUID(), "Old", 3);
    when(criteria.findByActiveTrue()).thenReturn(List.of(old));

    List<Criterion> created =
        service.replaceGrid(
            List.of(
                new CriterionDraft("Teamwork", 5),
                new CriterionDraft("Rigor", 4),
                new CriterionDraft("Autonomy", 5)));

    assertThat(old.isActive()).isFalse();
    assertThat(created).extracting(Criterion::getLabel).containsExactly("Teamwork", "Rigor", "Autonomy");
    assertThat(created).allMatch(Criterion::isActive);
  }

  @Test
  void refusesAnEmptyGrid() {
    assertThatThrownBy(() -> service.replaceGrid(List.of()))
        .isInstanceOf(InvalidAppraisalException.class);
    verify(criteria, never()).saveAll(any());
  }

  @Test
  void refusesACriterionWithoutLabelOrLevel() {
    assertThatThrownBy(() -> service.replaceGrid(List.of(new CriterionDraft(" ", 5))))
        .isInstanceOf(InvalidAppraisalException.class);
    assertThatThrownBy(() -> service.replaceGrid(List.of(new CriterionDraft("Teamwork", 0))))
        .isInstanceOf(InvalidAppraisalException.class);
  }

  @Test
  void aSubmittedAppraisalKeepsItsCriteriaWhenTheGridChanges() {
    Criterion teamwork = new Criterion(UUID.randomUUID(), "Teamwork", 5);
    UUID author = UUID.randomUUID();
    Appraisal appraisal = Appraisal.draft(UUID.randomUUID(), UUID.randomUUID(), author, "2030-S1");
    appraisal.replaceScores(Map.of(teamwork.getId(), 4));
    appraisal.submit(author, Map.of(teamwork.getId(), teamwork));
    when(criteria.findByActiveTrue()).thenReturn(List.of(teamwork));

    service.replaceGrid(List.of(new CriterionDraft("Rigor", 3)));

    assertThat(appraisal.getScores()).containsOnlyKeys(teamwork.getId());
    assertThat(appraisal.getScores().get(teamwork.getId())).isEqualTo(4);
  }
}
