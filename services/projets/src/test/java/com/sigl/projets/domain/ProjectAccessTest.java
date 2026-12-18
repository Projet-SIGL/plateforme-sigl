package com.sigl.projets.domain;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;

import java.time.LocalDate;
import java.util.HashSet;
import java.util.Set;
import java.util.UUID;
import java.util.stream.Collectors;
import java.util.stream.IntStream;
import org.junit.jupiter.api.Test;
import org.springframework.test.util.ReflectionTestUtils;

class ProjectAccessTest {

  private final UUID manager = UUID.randomUUID();
  private final Project project =
      Project.create(
          manager, "Intranet", "New intranet", "DSI", LocalDate.of(2026, 9, 1), LocalDate.of(2027, 6, 30),
          VisibilityLevel.INTERNAL_PUBLIC);

  @Test
  void theManagerChangesTheVisibilityLevel() {
    project.changeVisibility(manager, VisibilityLevel.RESTRICTED);

    assertThat(project.getVisibilityLevel()).isEqualTo(VisibilityLevel.RESTRICTED);
  }

  @Test
  void aMemberWhoIsNotTheManagerCannotChangeIt() {
    assertThatThrownBy(() -> project.changeVisibility(UUID.randomUUID(), VisibilityLevel.CONFIDENTIAL))
        .isInstanceOf(ForbiddenActionException.class);
    assertThat(project.getVisibilityLevel()).isEqualTo(VisibilityLevel.INTERNAL_PUBLIC);
  }

  @Test
  void theLevelIsRequired() {
    assertThatThrownBy(() -> project.changeVisibility(manager, null))
        .isInstanceOf(InvalidRequestException.class);
  }

  @Test
  void aClosedProjectNoLongerChanges() {
    ReflectionTestUtils.setField(project, "status", ProjectStatus.CLOSED);

    assertThatThrownBy(() -> project.changeVisibility(manager, VisibilityLevel.CONFIDENTIAL))
        .isInstanceOf(IllegalTransitionException.class);
    assertThatThrownBy(() -> project.authorizeByName(manager, Set.of()))
        .isInstanceOf(IllegalTransitionException.class);
  }

  @Test
  void theManagerNamesTheUsersWhoSeeTheProject() {
    UUID alice = UUID.randomUUID();
    UUID bob = UUID.randomUUID();
    project.authorizeByName(manager, Set.of(alice, bob));

    project.authorizeByName(manager, Set.of(bob, manager));

    assertThat(project.getAuthorizedUserIds()).containsExactly(bob);
  }

  @Test
  void onlyTheManagerNamesUsers() {
    assertThatThrownBy(() -> project.authorizeByName(UUID.randomUUID(), Set.of(UUID.randomUUID())))
        .isInstanceOf(ForbiddenActionException.class);
  }

  @Test
  void refusesAMissingListOrAnEmptyEntry() {
    Set<UUID> withNull = new HashSet<>();
    withNull.add(null);

    assertThatThrownBy(() -> project.authorizeByName(manager, null)).isInstanceOf(InvalidRequestException.class);
    assertThatThrownBy(() -> project.authorizeByName(manager, withNull)).isInstanceOf(InvalidRequestException.class);
  }

  @Test
  void refusesTooManyUsers() {
    Set<UUID> many =
        IntStream.rangeClosed(0, Project.MAX_AUTHORIZED_USERS).mapToObj(i -> UUID.randomUUID()).collect(Collectors.toSet());

    assertThatThrownBy(() -> project.authorizeByName(manager, many)).isInstanceOf(InvalidRequestException.class);
  }
}
