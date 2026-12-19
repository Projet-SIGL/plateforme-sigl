package com.sigl.projets.domain;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;

import java.time.LocalDate;
import java.util.UUID;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.ValueSource;

class AssignmentTest {

  private static final LocalDate JAN_5 = LocalDate.of(2027, 1, 5);
  private static final LocalDate APR_30 = LocalDate.of(2027, 4, 30);

  private static Assignment assignment(int rate) {
    return new Assignment(
        UUID.randomUUID(), UUID.randomUUID(), " Développeur ", rate, JAN_5, APR_30);
  }

  @Test
  void aNewAssignmentIsProposed() {
    Assignment assignment = assignment(60);

    assertThat(assignment.getStatus()).isEqualTo(AssignmentStatus.PROPOSED);
    assertThat(assignment.getRole()).isEqualTo("Développeur");
    assertThat(assignment.getAssignmentRate()).isEqualTo(60);
  }

  @ParameterizedTest
  @ValueSource(ints = {0, -10, 101})
  void theRateStaysWithinOneAndOneHundred(int rate) {
    assertThatThrownBy(() -> assignment(rate)).isInstanceOf(InvalidRequestException.class);
  }

  @Test
  void aFullTimeAssignmentIsAccepted() {
    assertThat(assignment(100).getAssignmentRate()).isEqualTo(100);
  }

  @Test
  void theStartDateCannotFollowTheEndDate() {
    assertThatThrownBy(
            () -> new Assignment(UUID.randomUUID(), UUID.randomUUID(), "Dev", 50, APR_30, JAN_5))
        .isInstanceOf(InvalidRequestException.class);
  }

  @Test
  void aOneDayAssignmentIsAccepted() {
    Assignment assignment =
        new Assignment(UUID.randomUUID(), UUID.randomUUID(), "Dev", 50, JAN_5, JAN_5);

    assertThat(assignment.overlaps(JAN_5, JAN_5)).isTrue();
  }

  @Test
  void theRoleIsRequiredAndBounded() {
    UUID project = UUID.randomUUID();
    UUID apprentice = UUID.randomUUID();
    assertThatThrownBy(() -> new Assignment(project, apprentice, "  ", 50, JAN_5, APR_30))
        .isInstanceOf(InvalidRequestException.class);
    assertThatThrownBy(
            () -> new Assignment(project, apprentice, "x".repeat(101), 50, JAN_5, APR_30))
        .isInstanceOf(InvalidRequestException.class);
  }

  @Test
  void theMasterValidatesOrRejectsAProposedAssignmentOnce() {
    Assignment validated = assignment(50);
    validated.validate();
    assertThat(validated.getStatus()).isEqualTo(AssignmentStatus.VALIDATED);
    assertThatThrownBy(validated::reject).isInstanceOf(IllegalTransitionException.class);

    Assignment rejected = assignment(50);
    rejected.reject();
    assertThat(rejected.getStatus()).isEqualTo(AssignmentStatus.REJECTED);
    assertThatThrownBy(rejected::validate).isInstanceOf(IllegalTransitionException.class);
  }

  @Test
  void aValidatedAssignmentEndsEarly() {
    Assignment assignment = assignment(50);
    assignment.validate();

    assignment.end(LocalDate.of(2027, 2, 28));

    assertThat(assignment.getStatus()).isEqualTo(AssignmentStatus.ENDED);
    assertThat(assignment.getEndDate()).isEqualTo(LocalDate.of(2027, 2, 28));
  }

  @Test
  void onlyAValidatedAssignmentCanEnd() {
    Assignment proposed = assignment(50);

    assertThatThrownBy(() -> proposed.end(LocalDate.of(2027, 2, 28)))
        .isInstanceOf(IllegalTransitionException.class);
  }

  @Test
  void theLastDayFallsWithinThePeriod() {
    Assignment assignment = assignment(50);
    assignment.validate();

    assertThatThrownBy(() -> assignment.end(JAN_5.minusDays(1)))
        .isInstanceOf(InvalidRequestException.class);
    assertThatThrownBy(() -> assignment.end(APR_30.plusDays(1)))
        .isInstanceOf(InvalidRequestException.class);
    assertThat(assignment.getStatus()).isEqualTo(AssignmentStatus.VALIDATED);
  }

  @Test
  void overlapIncludesBothBounds() {
    Assignment assignment = assignment(50);

    assertThat(assignment.overlaps(APR_30, APR_30.plusDays(10))).isTrue();
    assertThat(assignment.overlaps(JAN_5.minusDays(10), JAN_5)).isTrue();
    assertThat(assignment.overlaps(APR_30.plusDays(1), APR_30.plusDays(10))).isFalse();
  }
}
