package com.sigl.projets.application;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.never;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

import com.sigl.projets.application.MilestoneService.PlannedMilestone;
import com.sigl.projets.domain.ForbiddenActionException;
import com.sigl.projets.domain.IllegalTransitionException;
import com.sigl.projets.domain.InvalidRequestException;
import com.sigl.projets.domain.Milestone;
import com.sigl.projets.domain.NotFoundException;
import com.sigl.projets.domain.Project;
import com.sigl.projets.domain.ProjectStatus;
import com.sigl.projets.domain.ScheduleConflict;
import com.sigl.projets.domain.VisibilityLevel;
import com.sigl.projets.infrastructure.MilestoneRepository;
import com.sigl.projets.infrastructure.ProjectRepository;
import java.time.LocalDate;
import java.util.List;
import java.util.Optional;
import java.util.UUID;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;
import org.mockito.junit.jupiter.MockitoSettings;
import org.mockito.quality.Strictness;
import org.springframework.test.util.ReflectionTestUtils;

@ExtendWith(MockitoExtension.class)
@MockitoSettings(strictness = Strictness.LENIENT)
class MilestoneServiceTest {

  private static final LocalDate EXAM_DAY = LocalDate.of(2030, 5, 15);

  @Mock ProjectRepository projects;
  @Mock MilestoneRepository milestones;
  @Mock ScheduleConflictDetector conflictDetector;

  private MilestoneService service;
  private final UUID manager = UUID.randomUUID();
  private final Project project =
      Project.create(
          manager, "Intranet", "Nouvel intranet", "DSI", LocalDate.of(2030, 4, 1),
          LocalDate.of(2030, 6, 30), VisibilityLevel.INTERNAL_PUBLIC);

  @BeforeEach
  void setUp() {
    service = new MilestoneService(projects, milestones, conflictDetector);
    when(projects.findById(project.getId())).thenReturn(Optional.of(project));
    when(milestones.save(any(Milestone.class))).thenAnswer(i -> i.getArgument(0));
    when(conflictDetector.conflictsOn(any(), any())).thenReturn(List.of());
  }

  @Test
  void theProjectManagerCreatesAMilestone() {
    PlannedMilestone planned = service.create(manager, project.getId(), "Recette V1", EXAM_DAY);

    assertThat(planned.milestone().getProjectId()).isEqualTo(project.getId());
    assertThat(planned.conflicts()).isEmpty();
    verify(milestones).save(planned.milestone());
  }

  @Test
  void r5AConflictIsReturnedWithoutBlockingTheCreation() {
    ScheduleConflict exam = new ScheduleConflict(UUID.randomUUID(), EXAM_DAY, "EXAM");
    when(conflictDetector.conflictsOn(project.getId(), EXAM_DAY)).thenReturn(List.of(exam));

    PlannedMilestone planned = service.create(manager, project.getId(), "Recette V1", EXAM_DAY);

    assertThat(planned.conflicts()).containsExactly(exam);
    verify(milestones).save(planned.milestone());
  }

  @Test
  void r2ADateOutsideTheProjectIsNotSaved() {
    assertThatThrownBy(
            () -> service.create(manager, project.getId(), "Trop tard", LocalDate.of(2030, 7, 1)))
        .isInstanceOf(InvalidRequestException.class);
    verify(milestones, never()).save(any());
  }

  @Test
  void anotherUserIsRefused() {
    assertThatThrownBy(() -> service.create(UUID.randomUUID(), project.getId(), "R", EXAM_DAY))
        .isInstanceOf(ForbiddenActionException.class);
    verify(milestones, never()).save(any());
  }

  @Test
  void anUnknownProjectIsNotFound() {
    UUID unknown = UUID.randomUUID();
    when(projects.findById(unknown)).thenReturn(Optional.empty());

    assertThatThrownBy(() -> service.create(manager, unknown, "R", EXAM_DAY))
        .isInstanceOf(NotFoundException.class);
  }

  @Test
  void aClosedProjectKeepsItsMilestones() {
    ReflectionTestUtils.setField(project, "status", ProjectStatus.CLOSED);

    assertThatThrownBy(() -> service.create(manager, project.getId(), "R", EXAM_DAY))
        .isInstanceOf(IllegalTransitionException.class);
    verify(milestones, never()).save(any());
  }
}
