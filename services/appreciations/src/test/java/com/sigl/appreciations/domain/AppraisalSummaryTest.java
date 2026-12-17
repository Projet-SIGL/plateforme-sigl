package com.sigl.appreciations.domain;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;

import java.lang.reflect.Field;
import java.util.Set;
import java.util.UUID;
import org.junit.jupiter.api.Test;

class AppraisalSummaryTest {

  private final UUID hr = UUID.randomUUID();

  private AppraisalSummary generated() {
    return AppraisalSummary.generate(
        UUID.randomUUID(), "2030-S1", hr, Set.of(UUID.randomUUID()), new byte[] {1});
  }

  private static void validate(AppraisalSummary summary) throws Exception {
    Field field = AppraisalSummary.class.getDeclaredField("validatedByMaster");
    field.setAccessible(true);
    field.set(summary, true);
  }

  @Test
  void needsAtLeastOneSubmittedAppraisal() {
    assertThatThrownBy(
            () -> AppraisalSummary.generate(UUID.randomUUID(), "2030-S1", hr, Set.of(), new byte[0]))
        .isInstanceOf(IllegalTransitionException.class);
  }

  @Test
  void isGeneratedNeitherValidatedNorSent() {
    AppraisalSummary summary = generated();

    assertThat(summary.isValidatedByMaster()).isFalse();
    assertThat(summary.isSentToSchool()).isFalse();
  }

  @Test
  void cannotBeSentBeforeTheMasterValidated() {
    assertThatThrownBy(() -> generated().markSent()).isInstanceOf(IllegalTransitionException.class);
  }

  @Test
  void isSentOnceValidated() throws Exception {
    AppraisalSummary summary = generated();
    validate(summary);

    summary.markSent();

    assertThat(summary.isSentToSchool()).isTrue();
  }

  @Test
  void cannotBeSentTwice() throws Exception {
    AppraisalSummary summary = generated();
    validate(summary);
    summary.markSent();

    assertThatThrownBy(summary::markSent).isInstanceOf(IllegalTransitionException.class);
  }
}
