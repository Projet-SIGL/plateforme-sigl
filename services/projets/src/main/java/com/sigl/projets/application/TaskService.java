package com.sigl.projets.application;

import com.sigl.projets.application.ProjectService.Viewer;
import com.sigl.projets.domain.ForbiddenActionException;
import com.sigl.projets.domain.IllegalTransitionException;
import com.sigl.projets.domain.InvalidRequestException;
import com.sigl.projets.domain.NotFoundException;
import com.sigl.projets.domain.Project;
import com.sigl.projets.domain.Task;
import com.sigl.projets.domain.TaskStatus;
import com.sigl.projets.infrastructure.ProjectRepository;
import com.sigl.projets.infrastructure.TaskRepository;
import com.sigl.projets.infrastructure.TeamRepository;
import java.util.ArrayList;
import java.util.EnumMap;
import java.util.List;
import java.util.Map;
import java.util.UUID;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

/** Story C04: the project manager creates and assigns tasks; the project follows them by state. */
@Service
public class TaskService {

  private final TaskRepository tasks;
  private final ProjectRepository projects;
  private final TeamRepository teams;
  private final ProjectService projectService;

  public TaskService(
      TaskRepository tasks, ProjectRepository projects, TeamRepository teams, ProjectService projectService) {
    this.tasks = tasks;
    this.projects = projects;
    this.teams = teams;
    this.projectService = projectService;
  }

  @Transactional
  public Task create(UUID requesterId, UUID projectId, String title, String description, UUID assigneeId) {
    Project project = managedProject(requesterId, projectId);
    Task task = new Task(project.getId(), title, description);
    if (assigneeId != null) {
      task.assignTo(requireMember(project, assigneeId));
    }
    return tasks.save(task);
  }

  @Transactional
  public Task assign(UUID requesterId, UUID projectId, UUID taskId, UUID assigneeId) {
    Project project = managedProject(requesterId, projectId);
    Task task =
        tasks.findByIdAndProjectId(taskId, projectId).orElseThrow(() -> new NotFoundException("Task not found"));
    task.assignTo(requireMember(project, assigneeId));
    return tasks.save(task);
  }

  /** The task board: every state, in the order of the state diagram, even when empty. */
  @Transactional(readOnly = true)
  public Map<TaskStatus, List<Task>> board(Viewer viewer, UUID projectId) {
    projectService.details(viewer, projectId); // rule R8: 403 if the viewer may not see the project
    Map<TaskStatus, List<Task>> board = new EnumMap<>(TaskStatus.class);
    for (TaskStatus status : TaskStatus.values()) {
      board.put(status, new ArrayList<>());
    }
    tasks.findByProjectIdOrderByTitle(projectId).forEach(t -> board.get(t.getStatus()).add(t));
    return board;
  }

  /** "My tasks": the tasks assigned to the caller, whatever the project. */
  @Transactional(readOnly = true)
  public List<Task> assignedTo(UUID userId) {
    return tasks.findByAssigneeIdOrderByTitle(userId);
  }

  private Project managedProject(UUID requesterId, UUID projectId) {
    Project project =
        projects
            .findById(projectId)
            .orElseThrow(() -> new ForbiddenActionException(ProjectService.NO_ACCESS));
    if (!project.isManagedBy(requesterId)) {
      throw new ForbiddenActionException("Only the manager of this project manages its tasks");
    }
    if (project.isFrozen()) {
      throw new IllegalTransitionException("A closed or archived project can no longer change");
    }
    return project;
  }

  /** A member of a team of the project, or its manager; anyone else is refused with 400. */
  private UUID requireMember(Project project, UUID userId) {
    if (userId == null) {
      throw new InvalidRequestException("The assignee is required");
    }
    boolean member =
        project.isManagedBy(userId)
            || teams.findByProjectIdOrderByName(project.getId()).stream()
                .anyMatch(team -> team.getMemberIds().contains(userId));
    if (!member) {
      throw new InvalidRequestException("The assignee must be a member of the project");
    }
    return userId;
  }
}
