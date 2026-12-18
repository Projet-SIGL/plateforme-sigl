package com.sigl.projets.api;

import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.eq;
import static org.mockito.ArgumentMatchers.isNull;
import static org.mockito.Mockito.when;
import static org.springframework.security.test.web.servlet.request.SecurityMockMvcRequestPostProcessors.jwt;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.put;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

import com.sigl.projets.application.TaskService;
import com.sigl.projets.domain.ForbiddenActionException;
import com.sigl.projets.domain.InvalidRequestException;
import com.sigl.projets.domain.Task;
import com.sigl.projets.domain.TaskStatus;
import java.util.ArrayList;
import java.util.EnumMap;
import java.util.List;
import java.util.Map;
import java.util.UUID;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.autoconfigure.web.servlet.WebMvcTest;
import org.springframework.boot.test.mock.mockito.MockBean;
import org.springframework.context.annotation.Import;
import org.springframework.http.MediaType;
import org.springframework.security.core.authority.SimpleGrantedAuthority;
import org.springframework.security.oauth2.jwt.JwtDecoder;
import org.springframework.test.web.servlet.MockMvc;
import org.springframework.test.web.servlet.request.MockHttpServletRequestBuilder;

@WebMvcTest(TaskController.class)
@Import({SecurityConfig.class, ApiExceptionHandler.class})
class TaskControllerTest {

  @Autowired MockMvc mvc;
  @MockBean TaskService service;
  @MockBean JwtDecoder jwtDecoder;

  private final UUID user = UUID.randomUUID();
  private final UUID project = UUID.randomUUID();

  private <T extends MockHttpServletRequestBuilder> T as(T request, String role) {
    request
        .with(jwt().jwt(j -> j.subject(user.toString())).authorities(new SimpleGrantedAuthority("ROLE_" + role)))
        .contentType(MediaType.APPLICATION_JSON);
    return request;
  }

  @Test
  void theManagerCreatesATask() throws Exception {
    when(service.create(eq(user), eq(project), eq("Write the API"), isNull(), isNull()))
        .thenReturn(new Task(project, "Write the API", null));

    mvc.perform(as(post("/api/projets/{id}/taches", project), "PROJECT_MANAGER").content("{\"title\":\"Write the API\"}"))
        .andExpect(status().isCreated())
        .andExpect(jsonPath("$.status").value("TO_DO"))
        .andExpect(jsonPath("$.title").value("Write the API"));
  }

  @Test
  void aTaskWithoutTitleIsRefused() throws Exception {
    mvc.perform(as(post("/api/projets/{id}/taches", project), "PROJECT_MANAGER").content("{\"title\":\" \"}"))
        .andExpect(status().isBadRequest());
  }

  @Test
  void anAssigneeOutsideTheProjectIsRefused() throws Exception {
    when(service.assign(any(), any(), any(), any())).thenThrow(new InvalidRequestException("not a member"));

    mvc.perform(
            as(put("/api/projets/{id}/taches/{t}/assignation", project, UUID.randomUUID()), "PROJECT_MANAGER")
                .content("{\"assigneeId\":\"" + UUID.randomUUID() + "\"}"))
        .andExpect(status().isBadRequest());
  }

  @Test
  void anotherProjectManagerIsRefused() throws Exception {
    when(service.create(any(), any(), any(), any(), any())).thenThrow(new ForbiddenActionException("not the manager"));

    mvc.perform(as(post("/api/projets/{id}/taches", project), "PROJECT_MANAGER").content("{\"title\":\"API\"}"))
        .andExpect(status().isForbidden());
  }

  @Test
  void aCollaboratorCannotCreateOrAssign() throws Exception {
    mvc.perform(as(post("/api/projets/{id}/taches", project), "COLLABORATOR").content("{\"title\":\"API\"}"))
        .andExpect(status().isForbidden());
    mvc.perform(
            as(put("/api/projets/{id}/taches/{t}/assignation", project, UUID.randomUUID()), "COLLABORATOR")
                .content("{\"assigneeId\":\"" + user + "\"}"))
        .andExpect(status().isForbidden());
  }

  @Test
  void theBoardListsEveryState() throws Exception {
    Map<TaskStatus, List<Task>> board = new EnumMap<>(TaskStatus.class);
    for (TaskStatus status : TaskStatus.values()) {
      board.put(status, new ArrayList<>());
    }
    board.get(TaskStatus.TO_DO).add(new Task(project, "API", null));
    when(service.board(any(), eq(project))).thenReturn(board);

    mvc.perform(as(get("/api/projets/{id}/taches", project), "COLLABORATOR"))
        .andExpect(status().isOk())
        .andExpect(jsonPath("$.TO_DO[0].title").value("API"))
        .andExpect(jsonPath("$.DONE").isEmpty());
  }

  @Test
  void aSchoolUserCannotSeeTheBoard() throws Exception {
    mvc.perform(as(get("/api/projets/{id}/taches", project), "SCHOOL")).andExpect(status().isForbidden());
  }

  @Test
  void aMemberListsTheirTasks() throws Exception {
    when(service.assignedTo(user)).thenReturn(List.of(new Task(project, "API", null)));

    mvc.perform(as(get("/api/projets/taches/miennes"), "APPRENTICE"))
        .andExpect(status().isOk())
        .andExpect(jsonPath("$[0].title").value("API"));
  }
}
