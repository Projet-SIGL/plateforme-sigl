package com.sigl.projets.application;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.never;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

import com.sigl.projets.application.ProjectService.NewProject;
import com.sigl.projets.domain.DuplicateResourceException;
import com.sigl.projets.domain.InvalidRequestException;
import com.sigl.projets.domain.Project;
import com.sigl.projets.domain.VisibilityLevel;
import com.sigl.projets.infrastructure.ProjectRepository;
import java.time.LocalDate;
import java.util.UUID;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;

@ExtendWith(MockitoExtension.class)
class ProjectServiceTest {

  @Mock ProjectRepository projects;

  private ProjectService service;
  private final UUID manager = UUID.randomUUID();

  private static NewProject request(String name, LocalDate start, LocalDate end) {
    return new NewProject(name, "Nouvel intranet", "DSI", start, end, VisibilityLevel.INTERNAL_PUBLIC);
  }

  @BeforeEach
  void setUp() {
    service = new ProjectService(projects);
  }

  @Test
  void theProjectIsSavedWithItsCreatorAsManager() {
    when(projects.existsByNameIgnoreCase("Refonte de l'intranet")).thenReturn(false);
    when(projects.save(any(Project.class))).thenAnswer(i -> i.getArgument(0));

    Project project =
        service.create(
            manager,
            request("Refonte de l'intranet", LocalDate.of(2030, 4, 1), LocalDate.of(2030, 6, 30)));

    assertThat(project.getManagerId()).isEqualTo(manager);
    verify(projects).save(project);
  }

  @Test
  void aSecondProjectWithTheSameNameIsRefused() {
    when(projects.existsByNameIgnoreCase("Refonte de l'intranet")).thenReturn(true);

    assertThatThrownBy(
            () ->
                service.create(
                    manager,
                    request(
                        "Refonte de l'intranet", LocalDate.of(2030, 4, 1), LocalDate.of(2030, 6, 30))))
        .isInstanceOf(DuplicateResourceException.class);
    verify(projects, never()).save(any());
  }

  @Test
  void inconsistentDatesAreRefusedBeforeAnyQuery() {
    assertThatThrownBy(
            () ->
                service.create(
                    manager, request("P", LocalDate.of(2030, 6, 30), LocalDate.of(2030, 4, 1))))
        .isInstanceOf(InvalidRequestException.class);
    verify(projects, never()).save(any());
  }
}
