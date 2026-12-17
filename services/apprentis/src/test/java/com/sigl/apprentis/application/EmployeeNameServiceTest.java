package com.sigl.apprentis.application;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.verifyNoInteractions;
import static org.mockito.Mockito.when;

import com.sigl.apprentis.domain.EmployeeName;
import com.sigl.apprentis.domain.InvalidRequestException;
import java.util.List;
import java.util.Optional;
import java.util.Set;
import java.util.UUID;
import java.util.stream.Collectors;
import java.util.stream.IntStream;
import org.junit.jupiter.api.Test;

class EmployeeNameServiceTest {

  private final EmployeeDirectory directory = mock(EmployeeDirectory.class);
  private final EmployeeNameService service = new EmployeeNameService(directory);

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
}
