package com.sigl.projets.domain;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;

import java.time.LocalDate;
import java.util.UUID;
import org.junit.jupiter.api.Test;

class ProjectCreationTest {

  private final UUID manager = UUID.randomUUID();
  private final LocalDate april1 = LocalDate.of(2030, 4, 1);
  private final LocalDate june30 = LocalDate.of(2030, 6, 30);

  @Test
  void aNewProjectIsADraftManagedByItsCreator() {
    Project project =
        Project.create(
            manager, " Refonte de l'intranet ", "Nouvel intranet", "DSI", april1, june30,
            VisibilityLevel.RESTRICTED);

    assertThat(project.getStatus()).isEqualTo(ProjectStatus.DRAFT);
    assertThat(project.isManagedBy(manager)).isTrue();
    assertThat(project.getName()).isEqualTo("Refonte de l'intranet");
    assertThat(project.getVisibilityLevel()).isEqualTo(VisibilityLevel.RESTRICTED);
  }

  @Test
  void aOneDayProjectIsAccepted() {
    assertThat(
            Project.create(manager, "Atelier", "Une journée", "RH", april1, april1,
                VisibilityLevel.INTERNAL_PUBLIC))
        .isNotNull();
  }

  @Test
  void theEndDateCannotBeBeforeTheStartDate() {
    assertThatThrownBy(
            () ->
                Project.create(manager, "P", "D", "C", june30, april1,
                    VisibilityLevel.INTERNAL_PUBLIC))
        .isInstanceOf(InvalidRequestException.class);
  }

  @Test
  void nameDescriptionAndClientAreRequired() {
    assertThatThrownBy(
            () -> Project.create(manager, " ", "D", "C", april1, june30, VisibilityLevel.CONFIDENTIAL))
        .isInstanceOf(InvalidRequestException.class);
    assertThatThrownBy(
            () -> Project.create(manager, "P", null, "C", april1, june30, VisibilityLevel.CONFIDENTIAL))
        .isInstanceOf(InvalidRequestException.class);
    assertThatThrownBy(
            () -> Project.create(manager, "P", "D", "", april1, june30, VisibilityLevel.CONFIDENTIAL))
        .isInstanceOf(InvalidRequestException.class);
  }

  @Test
  void datesAndVisibilityAreRequired() {
    assertThatThrownBy(
            () -> Project.create(manager, "P", "D", "C", null, june30, VisibilityLevel.CONFIDENTIAL))
        .isInstanceOf(InvalidRequestException.class);
    assertThatThrownBy(() -> Project.create(manager, "P", "D", "C", april1, june30, null))
        .isInstanceOf(InvalidRequestException.class);
  }
}
