package com.sigl.projets.application;

import com.sigl.projets.domain.ForbiddenActionException;
import com.sigl.projets.domain.IllegalTransitionException;
import com.sigl.projets.domain.Milestone;
import com.sigl.projets.domain.NotFoundException;
import com.sigl.projets.domain.Project;
import com.sigl.projets.domain.ScheduleConflict;
import com.sigl.projets.infrastructure.MilestoneRepository;
import com.sigl.projets.infrastructure.ProjectRepository;
import java.time.LocalDate;
import java.util.List;
import java.util.UUID;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

@Service
public class MilestoneService {

  /** The saved milestone and the R5 warnings, which never block the creation. */
  public record PlannedMilestone(Milestone milestone, List<ScheduleConflict> conflicts) {}

  private final ProjectRepository projects;
  private final MilestoneRepository milestones;
  private final ScheduleConflictDetector conflictDetector;

  public MilestoneService(
      ProjectRepository projects,
      MilestoneRepository milestones,
      ScheduleConflictDetector conflictDetector) {
    this.projects = projects;
    this.milestones = milestones;
    this.conflictDetector = conflictDetector;
  }

  @Transactional
  public PlannedMilestone create(UUID userId, UUID projectId, String label, LocalDate dueDate) {
    Project project =
        projects.findById(projectId).orElseThrow(() -> new NotFoundException("Project not found"));
    if (!project.isManagedBy(userId)) {
      throw new ForbiddenActionException("Only the project manager defines the milestones");
    }
    if (project.isFrozen()) {
      throw new IllegalTransitionException("The project is closed: its milestones cannot change");
    }
    Milestone milestone = milestones.save(Milestone.plan(project, label, dueDate));
    return new PlannedMilestone(
        milestone, conflictDetector.conflictsOn(project.getId(), milestone.getDueDate()));
  }
}
