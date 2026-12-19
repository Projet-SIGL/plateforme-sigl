package com.sigl.projets.domain;

import static org.assertj.core.api.Assertions.assertThat;

import java.time.LocalDate;
import java.util.List;
import java.util.UUID;
import org.junit.jupiter.api.Test;

/** Rule R1 and decision D04, with the figures of C06 scenarios 1 and 2 and RT-05 / RT-06. */
class AssignmentRatesTest {

  private static final UUID APPRENTICE = UUID.randomUUID();
  private static final LocalDate JAN_5 = LocalDate.of(2027, 1, 5);
  private static final LocalDate APR_30 = LocalDate.of(2027, 4, 30);

  private static Assignment proposed(int rate, LocalDate from, LocalDate to) {
    return new Assignment(UUID.randomUUID(), APPRENTICE, "Dev", rate, from, to);
  }

  private static Assignment validated(int rate, LocalDate from, LocalDate to) {
    Assignment assignment = proposed(rate, from, to);
    assignment.validate();
    return assignment;
  }

  @Test
  void thirtyPlusSixtyFits() {
    List<Assignment> existing = List.of(validated(30, JAN_5, APR_30));

    assertThat(AssignmentRates.peakRate(existing, JAN_5, APR_30)).isEqualTo(30);
    assertThat(AssignmentRates.fits(existing, 60, JAN_5, APR_30)).isTrue();
  }

  @Test
  void seventyPlusFortyIsRefusedButSeventyPlusThirtyFits() {
    List<Assignment> existing = List.of(validated(70, JAN_5, APR_30));

    assertThat(AssignmentRates.fits(existing, 40, JAN_5, APR_30)).isFalse();
    assertThat(AssignmentRates.fits(existing, 30, JAN_5, APR_30)).isTrue();
  }

  @Test
  void proposedAssignmentsCountTooButRejectedAndEndedDoNot() {
    Assignment rejected = proposed(50, JAN_5, APR_30);
    rejected.reject();
    Assignment ended = validated(50, JAN_5, APR_30);
    ended.end(APR_30);
    List<Assignment> existing = List.of(proposed(40, JAN_5, APR_30), rejected, ended);

    assertThat(AssignmentRates.peakRate(existing, JAN_5, APR_30)).isEqualTo(40);
  }

  @Test
  void assignmentsThatNeverShareADayDoNotAddUp() {
    List<Assignment> existing =
        List.of(
            validated(60, JAN_5, LocalDate.of(2027, 1, 31)),
            validated(60, LocalDate.of(2027, 3, 1), APR_30));

    assertThat(AssignmentRates.peakRate(existing, JAN_5, APR_30)).isEqualTo(60);
    assertThat(AssignmentRates.fits(existing, 40, JAN_5, APR_30)).isTrue();
    assertThat(AssignmentRates.fits(existing, 41, JAN_5, APR_30)).isFalse();
  }

  @Test
  void aSingleSharedDayIsEnough() {
    List<Assignment> existing =
        List.of(
            validated(50, JAN_5, LocalDate.of(2027, 2, 1)),
            validated(30, LocalDate.of(2027, 2, 1), APR_30));

    assertThat(AssignmentRates.peakRate(existing, JAN_5, APR_30)).isEqualTo(80);
  }

  @Test
  void onlyThePartInsideThePeriodCounts() {
    List<Assignment> existing =
        List.of(
            validated(80, JAN_5, LocalDate.of(2027, 1, 31)),
            validated(20, LocalDate.of(2027, 2, 1), APR_30));

    LocalDate march = LocalDate.of(2027, 3, 1);
    assertThat(AssignmentRates.peakRate(existing, march, APR_30)).isEqualTo(20);
  }

  @Test
  void noAssignmentMeansNoLoad() {
    assertThat(AssignmentRates.peakRate(List.of(), JAN_5, APR_30)).isZero();
    assertThat(AssignmentRates.fits(List.of(), 100, JAN_5, APR_30)).isTrue();
  }

  @Test
  void noOverloadedPeriodAtOneHundredPercent() {
    List<Assignment> assignments = List.of(validated(70, JAN_5, APR_30), proposed(30, JAN_5, APR_30));

    assertThat(AssignmentRates.overloadedPeriods(assignments, JAN_5, APR_30)).isEmpty();
  }

  @Test
  void overloadedPeriodsFollowTheTotalDayByDay() {
    LocalDate feb1 = LocalDate.of(2027, 2, 1);
    LocalDate feb28 = LocalDate.of(2027, 2, 28);
    LocalDate feb15 = LocalDate.of(2027, 2, 15);
    List<Assignment> assignments =
        List.of(
            validated(80, JAN_5, APR_30),
            proposed(30, feb1, feb28),
            proposed(10, feb15, feb28),
            // A rejected assignment never counts (D04).
            rejected(50, JAN_5, APR_30));

    assertThat(AssignmentRates.overloadedPeriods(assignments, JAN_5, APR_30))
        .containsExactly(
            new AssignmentRates.RatePeriod(feb1, LocalDate.of(2027, 2, 14), 110),
            new AssignmentRates.RatePeriod(feb15, feb28, 120));
  }

  @Test
  void overloadedPeriodsAreCutToTheRequestedPeriod() {
    List<Assignment> assignments = List.of(validated(80, JAN_5, APR_30), proposed(40, JAN_5, APR_30));
    LocalDate mar1 = LocalDate.of(2027, 3, 1);
    LocalDate mar31 = LocalDate.of(2027, 3, 31);

    assertThat(AssignmentRates.overloadedPeriods(assignments, mar1, mar31))
        .containsExactly(new AssignmentRates.RatePeriod(mar1, mar31, 120));
  }

  private static Assignment rejected(int rate, LocalDate from, LocalDate to) {
    Assignment assignment = proposed(rate, from, to);
    assignment.reject();
    return assignment;
  }
}
