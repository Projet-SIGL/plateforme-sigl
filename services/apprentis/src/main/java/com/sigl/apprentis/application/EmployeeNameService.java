package com.sigl.apprentis.application;

import com.sigl.apprentis.domain.EmployeeName;
import com.sigl.apprentis.domain.InvalidRequestException;
import com.sigl.apprentis.domain.ServiceUnavailableException;
import java.text.Collator;
import java.time.Duration;
import java.util.Collection;
import java.util.Comparator;
import java.util.List;
import java.util.Locale;
import java.util.Optional;
import java.util.UUID;
import java.util.concurrent.Callable;
import java.util.concurrent.CancellationException;
import java.util.concurrent.ExecutionException;
import java.util.concurrent.ExecutorService;
import java.util.concurrent.Executors;
import java.util.concurrent.Future;
import java.util.concurrent.TimeUnit;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.stereotype.Service;

/** Batch lookup of employee names, used by pages that only hold account ids (project teams). */
@Service
public class EmployeeNameService {

  /** The directory answers one id per call, so the batch is bounded to keep the response fast. */
  public static final int MAX_USER_IDS = 50;

  private static final Comparator<String> FRENCH_ORDER =
      Comparator.nullsLast(Collator.getInstance(Locale.FRENCH)::compare);

  /**
   * Sorted by last name then first name, so callers get a stable order from an unordered set.
   * The tie-break compares the ids as strings, as the React client does (useEmployeeNames).
   */
  static final Comparator<EmployeeName> BY_NAME =
      Comparator.comparing(EmployeeName::lastName, FRENCH_ORDER)
          .thenComparing(EmployeeName::firstName, FRENCH_ORDER)
          .thenComparing(name -> name.userId().toString());

  private final EmployeeDirectory directory;
  private final Duration batchTimeout;

  public EmployeeNameService(
      EmployeeDirectory directory,
      @Value("${sigl.employees.batch-timeout:5s}") Duration batchTimeout) {
    this.directory = directory;
    this.batchTimeout = batchTimeout;
  }

  /**
   * Unknown ids are left out of the result rather than failing the whole batch. The lookups run
   * in parallel under one time limit for the whole batch, so a slow directory cannot hold the
   * request for one read timeout per id.
   */
  public List<EmployeeName> namesOf(Collection<UUID> userIds) {
    if (userIds.isEmpty()) {
      throw new InvalidRequestException("At least one user id is required");
    }
    if (userIds.size() > MAX_USER_IDS) {
      throw new InvalidRequestException("At most " + MAX_USER_IDS + " user ids per request");
    }
    List<Callable<Optional<EmployeeName>>> lookups =
        userIds.stream()
            .distinct()
            .<Callable<Optional<EmployeeName>>>map(id -> () -> directory.findByUserId(id))
            .toList();
    return lookUpWithinTimeout(lookups).stream()
        .flatMap(Optional::stream)
        .sorted(BY_NAME)
        .toList();
  }

  private List<Optional<EmployeeName>> lookUpWithinTimeout(
      List<Callable<Optional<EmployeeName>>> lookups) {
    // Virtual threads: the lookups only wait on HTTP, so one thread per id costs nothing.
    try (ExecutorService executor = Executors.newVirtualThreadPerTaskExecutor()) {
      try {
        List<Future<Optional<EmployeeName>>> futures =
            executor.invokeAll(lookups, batchTimeout.toMillis(), TimeUnit.MILLISECONDS);
        return futures.stream().map(EmployeeNameService::resultOf).toList();
      } finally {
        // Interrupts the lookups still running past the time limit, so that close() does not
        // wait for them until their own read timeout.
        executor.shutdownNow();
      }
    } catch (InterruptedException e) {
      Thread.currentThread().interrupt();
      throw new ServiceUnavailableException("The user directory lookup was interrupted", e);
    }
  }

  private static Optional<EmployeeName> resultOf(Future<Optional<EmployeeName>> future) {
    try {
      return future.get();
    } catch (CancellationException e) {
      throw new ServiceUnavailableException("The user directory did not answer in time", e);
    } catch (ExecutionException e) {
      if (e.getCause() instanceof RuntimeException cause) {
        throw cause;
      }
      throw new ServiceUnavailableException("The user directory lookup failed", e);
    } catch (InterruptedException e) {
      Thread.currentThread().interrupt();
      throw new ServiceUnavailableException("The user directory lookup was interrupted", e);
    }
  }
}
