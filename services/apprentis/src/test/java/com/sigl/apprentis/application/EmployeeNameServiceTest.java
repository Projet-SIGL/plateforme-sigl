package com.sigl.apprentis.application;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.verifyNoInteractions;
import static org.mockito.Mockito.when;

import com.sigl.apprentis.domain.EmployeeName;
import com.sigl.apprentis.domain.InvalidRequestException;
import com.sigl.apprentis.domain.ServiceUnavailableException;
import java.time.Duration;
import java.time.Instant;
import java.util.List;
import java.util.Optional;
import java.util.Set;
import java.util.UUID;
import java.util.stream.Collectors;
import java.util.stream.IntStream;
import org.junit.jupiter.api.Test;

class EmployeeNameServiceTest {

  private final EmployeeDirectory directory = mock(EmployeeDirectory.class);
  private final EmployeeNameService service = new EmployeeNameService(directory, Duration.ofSeconds(2));

  private EmployeeName known(String firstName, String lastName) {
    EmployeeName name = new EmployeeName(UUID.randomUUID(), firstName, lastName);
    when(directory.findByUserId(name.userId())).thenReturn(Optional.of(name));
    return name;
  }

  @Test
  void sortsByLastNameThenFirstNameInFrenchOrder() {
    EmployeeName zoe = known("Zoé", "Durand");
    EmployeeName adele = known("Adèle", "Durand");
    EmployeeName emile = known("Émile", "Écuyer");
    EmployeeName bernard = known("Bernard", "Martin");

    List<EmployeeName> names =
        service.namesOf(Set.of(bernard.userId(), zoe.userId(), emile.userId(), adele.userId()));

    assertThat(names).containsExactly(adele, zoe, emile, bernard);
  }

  @Test
  void putsAccountsWithoutANameLast() {
    EmployeeName nameless = known(null, null);
    EmployeeName named = known("Alice", "Bernard");

    assertThat(service.namesOf(Set.of(nameless.userId(), named.userId())))
        .containsExactly(named, nameless);
  }

  @Test
  void leavesUnknownIdsOut() {
    EmployeeName alice = known("Alice", "Bernard");
    UUID unknown = UUID.randomUUID();
    when(directory.findByUserId(unknown)).thenReturn(Optional.empty());

    assertThat(service.namesOf(Set.of(alice.userId(), unknown))).containsExactly(alice);
  }

  @Test
  void rejectsAnEmptyList() {
    assertThatThrownBy(() -> service.namesOf(Set.of())).isInstanceOf(InvalidRequestException.class);
    verifyNoInteractions(directory);
  }

  @Test
  void acceptsTheMaximumBatchAndRejectsOneMore() {
    when(directory.findByUserId(any())).thenReturn(Optional.empty());
    Set<UUID> max =
        IntStream.range(0, EmployeeNameService.MAX_USER_IDS)
            .mapToObj(i -> UUID.randomUUID())
            .collect(Collectors.toSet());
    assertThat(service.namesOf(max)).isEmpty();

    Set<UUID> tooMany = new java.util.HashSet<>(max);
    tooMany.add(UUID.randomUUID());
    assertThatThrownBy(() -> service.namesOf(tooMany)).isInstanceOf(InvalidRequestException.class);
  }

  @Test
  void breaksNameTiesByTheIdAsAString() {
    EmployeeName second =
        new EmployeeName(UUID.fromString("b0000000-0000-0000-0000-000000000000"), "Alex", "Durand");
    EmployeeName first =
        new EmployeeName(UUID.fromString("a0000000-0000-0000-0000-000000000000"), "Alex", "Durand");
    when(directory.findByUserId(second.userId())).thenReturn(Optional.of(second));
    when(directory.findByUserId(first.userId())).thenReturn(Optional.of(first));

    assertThat(service.namesOf(Set.of(second.userId(), first.userId()))).containsExactly(first, second);
  }

  @Test
  void looksUpTheIdsInParallel() {
    when(directory.findByUserId(any()))
        .thenAnswer(
            call -> {
              Thread.sleep(300);
              return Optional.empty();
            });
    Set<UUID> ids =
        IntStream.range(0, 20).mapToObj(i -> UUID.randomUUID()).collect(Collectors.toSet());

    Instant start = Instant.now();
    service.namesOf(ids);

    // One after the other, 20 lookups of 300 ms would take 6 s.
    assertThat(Duration.between(start, Instant.now())).isLessThan(Duration.ofSeconds(2));
  }

  @Test
  void aBatchSlowerThanTheTimeLimitIsUnavailable() {
    EmployeeNameService strict = new EmployeeNameService(directory, Duration.ofMillis(200));
    when(directory.findByUserId(any()))
        .thenAnswer(
            call -> {
              Thread.sleep(5_000);
              return Optional.empty();
            });

    Instant start = Instant.now();
    assertThatThrownBy(() -> strict.namesOf(Set.of(UUID.randomUUID())))
        .isInstanceOf(ServiceUnavailableException.class);
    assertThat(Duration.between(start, Instant.now())).isLessThan(Duration.ofSeconds(2));
  }

  @Test
  void aDirectoryFailureIsPassedOnAsItIs() {
    ServiceUnavailableException failure = new ServiceUnavailableException("down", new RuntimeException());
    when(directory.findByUserId(any())).thenThrow(failure);

    assertThatThrownBy(() -> service.namesOf(Set.of(UUID.randomUUID()))).isSameAs(failure);
  }
}
