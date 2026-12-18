package com.sigl.projets.api;

import com.sigl.projets.application.ProjectService.Viewer;
import com.sigl.projets.application.TaskService;
import com.sigl.projets.domain.Task;
import com.sigl.projets.domain.TaskStatus;
import jakarta.validation.Valid;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Size;
import java.util.EnumMap;
import java.util.List;
import java.util.Map;
import java.util.UUID;
import org.springframework.http.HttpStatus;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.security.core.Authentication;
import org.springframework.security.core.annotation.AuthenticationPrincipal;
import org.springframework.security.oauth2.jwt.Jwt;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.PutMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.ResponseStatus;
import org.springframework.web.bind.annotation.RestController;

/** Story C04: tasks of a project. */
@RestController
@RequestMapping("/api/projets")
class TaskController {

  record NewTaskRequest(
      @NotBlank @Size(max = Task.MAX_TITLE_LENGTH) String title,
      @Size(max = Task.MAX_DESCRIPTION_LENGTH) String description,
      UUID assigneeId) {}

  record AssignmentRequest(@NotNull UUID assigneeId) {}

  record TaskResponse(
      UUID id, UUID projectId, String title, String description, UUID assigneeId, TaskStatus status) {
    static TaskResponse of(Task t) {
      return new TaskResponse(
          t.getId(), t.getProjectId(), t.getTitle(), t.getDescription(), t.getAssigneeId(), t.getStatus());
    }
  }

  /** Every role but SCHOOL (rule R7), as for the project page. */
  private static final String PROJECT_READERS =
      "hasAnyRole('ADMIN', 'HR', 'MANAGEMENT', 'PROJECT_MANAGER', 'APPRENTICE', 'MASTER',"
          + " 'COLLABORATOR')";

  private final TaskService service;

  TaskController(TaskService service) {
    this.service = service;
  }

  @PostMapping("/{projectId}/taches")
  @ResponseStatus(HttpStatus.CREATED)
  @PreAuthorize("hasRole('PROJECT_MANAGER')")
  TaskResponse create(
      @AuthenticationPrincipal Jwt jwt, @PathVariable UUID projectId, @Valid @RequestBody NewTaskRequest request) {
    return TaskResponse.of(
        service.create(userId(jwt), projectId, request.title(), request.description(), request.assigneeId()));
  }

  @PutMapping("/{projectId}/taches/{taskId}/assignation")
  @PreAuthorize("hasRole('PROJECT_MANAGER')")
  TaskResponse assign(
      @AuthenticationPrincipal Jwt jwt,
      @PathVariable UUID projectId,
      @PathVariable UUID taskId,
      @Valid @RequestBody AssignmentRequest request) {
    return TaskResponse.of(service.assign(userId(jwt), projectId, taskId, request.assigneeId()));
  }

  @GetMapping("/{projectId}/taches")
  @PreAuthorize(PROJECT_READERS)
  Map<TaskStatus, List<TaskResponse>> board(
      Authentication auth, @AuthenticationPrincipal Jwt jwt, @PathVariable UUID projectId) {
    Viewer viewer = new Viewer(userId(jwt), hasRole(auth, "MANAGEMENT"), hasRole(auth, "MASTER"));
    Map<TaskStatus, List<TaskResponse>> board = new EnumMap<>(TaskStatus.class);
    service.board(viewer, projectId)
        .forEach((status, list) -> board.put(status, list.stream().map(TaskResponse::of).toList()));
    return board;
  }

  @GetMapping("/taches/miennes")
  @PreAuthorize(PROJECT_READERS)
  List<TaskResponse> mine(@AuthenticationPrincipal Jwt jwt) {
    return service.assignedTo(userId(jwt)).stream().map(TaskResponse::of).toList();
  }

  private static UUID userId(Jwt jwt) {
    return UUID.fromString(jwt.getSubject());
  }

  private static boolean hasRole(Authentication auth, String role) {
    return auth.getAuthorities().stream().anyMatch(a -> a.getAuthority().equals("ROLE_" + role));
  }
}
