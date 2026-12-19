package com.sigl.projets.application;

import static org.assertj.core.api.Assertions.assertThatThrownBy;

import com.sigl.projets.application.ProjectService.Viewer;
import com.sigl.projets.domain.InvalidRequestException;
import com.sigl.projets.infrastructure.AssignmentRepository;
import com.sigl.projets.infrastructure.MilestoneRepository;
import java.time.LocalDate;
import java.util.UUID;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;

@ExtendWith(MockitoExtension.class)
class AssignmentDashboardServiceTest {

  @Mock AssignmentRepository assignments;
  @Mock MilestoneRepository milestones;
  @Mock ProjectService projects;
  @Mock ScheduleConflictDetector conflicts;

  private final Viewer hr = new Viewer(UUID.randomUUID(), false, false);

  private AssignmentDashboardService service() {
    return new AssignmentDashboardService(assignments, milestones, projects, conflicts);
  }

  @Test
  void thePeriodNeedsBothDates() {
    assertThatThrownBy(() -> service().dashboard(hr, null, LocalDate.of(2027, 1, 1)))
        .isInstanceOf(InvalidRequestException.class);
  }

  @Test
  void theStartMustNotBeAfterTheEnd() {
    assertThatThrownBy(() -> service().dashboard(hr, LocalDate.of(2027, 2, 1), LocalDate.of(2027, 1, 1)))
        .isInstanceOf(InvalidRequestException.class);
  }

  @Test
  void thePeriodIsLimited() {
    assertThatThrownBy(() -> service().dashboard(hr, LocalDate.of(2026, 1, 1), LocalDate.of(2027, 6, 1)))
        .isInstanceOf(InvalidRequestException.class);
  }
}
