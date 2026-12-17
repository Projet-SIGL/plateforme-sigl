package com.sigl.apprentis.application;

import com.sigl.apprentis.domain.EmployeeName;
import com.sigl.apprentis.domain.InvalidRequestException;
import java.text.Collator;
import java.util.Collection;
import java.util.Comparator;
import java.util.List;
import java.util.Locale;
import java.util.Optional;
import java.util.UUID;
import org.springframework.stereotype.Service;

/** Batch lookup of employee names, used by pages that only hold account ids (project teams). */
@Service
public class EmployeeNameService {

  /** The directory answers one id per call, so the batch is bounded to keep the response fast. */
  public static final int MAX_USER_IDS = 50;

  private static final Comparator<String> FRENCH_ORDER =
      Comparator.nullsLast(Collator.getInstance(Locale.FRENCH)::compare);

  /** Sorted by last name then first name, so callers get a stable order from an unordered set. */
  static final Comparator<EmployeeName> BY_NAME =
      Comparator.comparing(EmployeeName::lastName, FRENCH_ORDER)
          .thenComparing(EmployeeName::firstName, FRENCH_ORDER)
          .thenComparing(EmployeeName::userId);

  private final EmployeeDirectory directory;

  public EmployeeNameService(EmployeeDirectory directory) {
    this.directory = directory;
  }

  /** Unknown ids are left out of the result rather than failing the whole batch. */
  public List<EmployeeName> namesOf(Collection<UUID> userIds) {
    if (userIds.isEmpty()) {
      throw new InvalidRequestException("At least one user id is required");
    }
    if (userIds.size() > MAX_USER_IDS) {
      throw new InvalidRequestException("At most " + MAX_USER_IDS + " user ids per request");
    }
    return userIds.stream()
        .distinct()
        .map(directory::findByUserId)
        .flatMap(Optional::stream)
        .sorted(BY_NAME)
        .toList();
  }
}
