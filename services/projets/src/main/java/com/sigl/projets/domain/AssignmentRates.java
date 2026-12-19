package com.sigl.projets.domain;

import java.time.LocalDate;
import java.util.ArrayList;
import java.util.Collection;
import java.util.List;
import java.util.Map;
import java.util.TreeMap;

/**
 * Rule R1: on no day of a period may the rates of an apprentice's assignments add up to more than
 * 100 %. Assignments that never share a day do not add up, so the check uses the peak daily load,
 * not the sum of every overlapping assignment.
 */
public final class AssignmentRates {

  public static final int MAX_TOTAL_RATE = 100;

  private AssignmentRates() {}

  /**
   * Highest daily total, within {@code [from, to]}, of the assignments that count towards R1
   * (proposed and validated ones, decision D04). Returns 0 when none of them falls in the period.
   */
  public static int peakRate(Collection<Assignment> assignments, LocalDate from, LocalDate to) {
    // Rate changes by day: +rate on the first day, -rate on the day after the last one.
    TreeMap<LocalDate, Integer> changes = new TreeMap<>();
    for (Assignment assignment : assignments) {
      if (!assignment.getStatus().countsTowardsRate() || !assignment.overlaps(from, to)) {
        continue;
      }
      LocalDate first = max(assignment.getStartDate(), from);
      LocalDate dayAfterLast = min(assignment.getEndDate(), to).plusDays(1);
      changes.merge(first, assignment.getAssignmentRate(), Integer::sum);
      changes.merge(dayAfterLast, -assignment.getAssignmentRate(), Integer::sum);
    }
    int current = 0;
    int peak = 0;
    for (int change : changes.values()) {
      current += change;
      peak = Math.max(peak, current);
    }
    return peak;
  }

  /** Days {@code [start, end]} on which the total rate stays at {@code totalRate}. */
  public record RatePeriod(LocalDate start, LocalDate end, int totalRate) {}

  /**
   * Story C15: the periods within {@code [from, to]} where the assignments that count towards R1
   * add up to more than 100 %, merged while the total stays the same.
   */
  public static List<RatePeriod> overloadedPeriods(Collection<Assignment> assignments, LocalDate from, LocalDate to) {
    TreeMap<LocalDate, Integer> changes = new TreeMap<>();
    for (Assignment assignment : assignments) {
      if (!assignment.getStatus().countsTowardsRate() || !assignment.overlaps(from, to)) {
        continue;
      }
      changes.merge(max(assignment.getStartDate(), from), assignment.getAssignmentRate(), Integer::sum);
      changes.merge(min(assignment.getEndDate(), to).plusDays(1), -assignment.getAssignmentRate(), Integer::sum);
    }
    List<RatePeriod> periods = new ArrayList<>();
    int current = 0;
    LocalDate start = null;
    for (Map.Entry<LocalDate, Integer> change : changes.entrySet()) {
      if (start != null && change.getValue() != 0) {
        periods.add(new RatePeriod(start, change.getKey().minusDays(1), current));
        start = null;
      }
      current += change.getValue();
      if (start == null && current > MAX_TOTAL_RATE) {
        start = change.getKey();
      }
    }
    return periods;
  }

  /** True when adding {@code newRate} on {@code [from, to]} keeps every day at or below 100 %. */
  public static boolean fits(
      Collection<Assignment> assignments, int newRate, LocalDate from, LocalDate to) {
    return peakRate(assignments, from, to) + newRate <= MAX_TOTAL_RATE;
  }

  private static LocalDate max(LocalDate a, LocalDate b) {
    return a.isAfter(b) ? a : b;
  }

  private static LocalDate min(LocalDate a, LocalDate b) {
    return a.isBefore(b) ? a : b;
  }
}
