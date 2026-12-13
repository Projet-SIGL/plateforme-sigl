package com.sigl.projets.api;

import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.eq;
import static org.mockito.Mockito.when;
import static org.springframework.security.test.web.servlet.request.SecurityMockMvcRequestPostProcessors.jwt;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

import com.sigl.projets.application.MilestoneService;
import com.sigl.projets.application.MilestoneService.PlannedMilestone;
import com.sigl.projets.domain.ForbiddenActionException;
import com.sigl.projets.domain.InvalidRequestException;
import com.sigl.projets.domain.Milestone;
import com.sigl.projets.domain.Project;
import com.sigl.projets.domain.ScheduleConflict;
import com.sigl.projets.domain.VisibilityLevel;
import java.time.LocalDate;
import java.util.List;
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

@WebMvcTest(MilestoneController.class)
@Import({SecurityConfig.class, ApiExceptionHandler.class})
class MilestoneControllerTest {

  private static final String BODY = "{\"label\":\"Recette V1\",\"dueDate\":\"2030-05-15\"}";

  @Autowired MockMvc mvc;
  @MockBean MilestoneService service;
  @MockBean JwtDecoder jwtDecoder;

  private final UUID user = UUID.randomUUID();
  private final Project project =
      Project.create(
          user, "Intranet", "Nouvel intranet", "DSI", LocalDate.of(2030, 4, 1),
          LocalDate.of(2030, 6, 30), VisibilityLevel.INTERNAL_PUBLIC);

  private MockHttpServletRequestBuilder createAs(String role, String body) {
    return post("/api/projets/{projectId}/jalons", project.getId())
        .with(
            jwt()
                .jwt(j -> j.subject(user.toString()))
                .authorities(new SimpleGrantedAuthority("ROLE_" + role)))
        .contentType(MediaType.APPLICATION_JSON)
        .content(body);
  }

  @Test
  void requiresAToken() throws Exception {
    mvc.perform(
            post("/api/projets/{projectId}/jalons", project.getId())
                .contentType(MediaType.APPLICATION_JSON)
                .content(BODY))
        .andExpect(status().isUnauthorized());
  }

  @Test
  void aMilestoneIsCreatedWithItsConflictWarnings() throws Exception {
    LocalDate day = LocalDate.of(2030, 5, 15);
    Milestone milestone = Milestone.plan(project, "Recette V1", day);
    ScheduleConflict exam = new ScheduleConflict(UUID.randomUUID(), day, "EXAM");
    when(service.create(eq(user), eq(project.getId()), eq("Recette V1"), eq(day)))
        .thenReturn(new PlannedMilestone(milestone, List.of(exam)));

    mvc.perform(createAs("PROJECT_MANAGER", BODY))
        .andExpect(status().isCreated())
        .andExpect(jsonPath("$.dueDate").value("2030-05-15"))
        .andExpect(jsonPath("$.conflicts[0].calendarEventType").value("EXAM"));
  }

  @Test
  void anApprenticeCannotCreateAMilestone() throws Exception {
    mvc.perform(createAs("APPRENTICE", BODY)).andExpect(status().isForbidden());
  }

  @Test
  void anotherProjectManagerIsRefused() throws Exception {
    when(service.create(any(), any(), any(), any()))
        .thenThrow(new ForbiddenActionException("not the manager"));

    mvc.perform(createAs("PROJECT_MANAGER", BODY)).andExpect(status().isForbidden());
  }

  @Test
  void r2ADateOutsideTheProjectAnswers400() throws Exception {
    when(service.create(any(), any(), any(), any()))
        .thenThrow(new InvalidRequestException("R2"));

    mvc.perform(createAs("PROJECT_MANAGER", BODY)).andExpect(status().isBadRequest());
  }

  @Test
  void missingFieldsAreListed() throws Exception {
    mvc.perform(createAs("PROJECT_MANAGER", "{}"))
        .andExpect(status().isBadRequest())
        .andExpect(jsonPath("$.invalidFields.length()").value(2));
  }
}
