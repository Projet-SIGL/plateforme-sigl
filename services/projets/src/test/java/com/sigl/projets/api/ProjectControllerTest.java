package com.sigl.projets.api;

import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.eq;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;
import static org.springframework.security.test.web.servlet.request.SecurityMockMvcRequestPostProcessors.jwt;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

import com.sigl.projets.application.ProjectService;
import com.sigl.projets.domain.DuplicateResourceException;
import com.sigl.projets.domain.InvalidRequestException;
import com.sigl.projets.domain.Project;
import com.sigl.projets.domain.VisibilityLevel;
import java.time.LocalDate;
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

@WebMvcTest(ProjectController.class)
@Import({SecurityConfig.class, ApiExceptionHandler.class})
class ProjectControllerTest {

  @Autowired MockMvc mvc;
  @MockBean ProjectService service;
  @MockBean JwtDecoder jwtDecoder;

  private final UUID user = UUID.randomUUID();

  private static final String VALID_BODY =
      """
      {"name":"Refonte de l'intranet","description":"Nouvel intranet","client":"DSI",
       "startDate":"2030-04-01","endDate":"2030-06-30","visibilityLevel":"RESTRICTED"}
      """;

  private MockHttpServletRequestBuilder createAs(String role, String body) {
    return post("/api/projets")
        .with(
            jwt()
                .jwt(j -> j.subject(user.toString()))
                .authorities(new SimpleGrantedAuthority("ROLE_" + role)))
        .contentType(MediaType.APPLICATION_JSON)
        .content(body);
  }

  @Test
  void requiresAToken() throws Exception {
    mvc.perform(post("/api/projets").contentType(MediaType.APPLICATION_JSON).content(VALID_BODY))
        .andExpect(status().isUnauthorized());
  }

  @Test
  void aProjectManagerCreatesADraftProject() throws Exception {
    Project created =
        Project.create(
            user, "Refonte de l'intranet", "Nouvel intranet", "DSI", LocalDate.of(2030, 4, 1),
            LocalDate.of(2030, 6, 30), VisibilityLevel.RESTRICTED);
    when(service.create(eq(user), any())).thenReturn(created);

    mvc.perform(createAs("PROJECT_MANAGER", VALID_BODY))
        .andExpect(status().isCreated())
        .andExpect(jsonPath("$.status").value("DRAFT"))
        .andExpect(jsonPath("$.projectManagerId").value(user.toString()))
        .andExpect(jsonPath("$.visibilityLevel").value("RESTRICTED"));
    verify(service).create(eq(user), any());
  }

  @Test
  void anApprenticeCannotCreateAProject() throws Exception {
    mvc.perform(createAs("APPRENTICE", VALID_BODY)).andExpect(status().isForbidden());
  }

  @Test
  void missingFieldsAreListed() throws Exception {
    mvc.perform(createAs("PROJECT_MANAGER", "{\"name\":\"Refonte\",\"description\":\"D\"}"))
        .andExpect(status().isBadRequest())
        .andExpect(jsonPath("$.invalidFields").isArray())
        .andExpect(jsonPath("$.invalidFields.length()").value(4));
  }

  @Test
  void inconsistentDatesAnswer400() throws Exception {
    when(service.create(eq(user), any())).thenThrow(new InvalidRequestException("dates"));

    mvc.perform(createAs("PROJECT_MANAGER", VALID_BODY)).andExpect(status().isBadRequest());
  }

  @Test
  void aDuplicateNameAnswers409() throws Exception {
    when(service.create(eq(user), any())).thenThrow(new DuplicateResourceException("taken"));

    mvc.perform(createAs("PROJECT_MANAGER", VALID_BODY)).andExpect(status().isConflict());
  }
}
