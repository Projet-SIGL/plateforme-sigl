package com.sigl.projets.api;

import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.eq;
import static org.mockito.Mockito.when;
import static org.springframework.security.test.web.servlet.request.SecurityMockMvcRequestPostProcessors.jwt;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.patch;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.put;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

import com.sigl.projets.application.ProjectAccessService;
import com.sigl.projets.application.ProjectService;
import com.sigl.projets.domain.ForbiddenActionException;
import com.sigl.projets.domain.Project;
import com.sigl.projets.domain.VisibilityLevel;
import java.time.LocalDate;
import java.util.Set;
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

@WebMvcTest({ProjectAccessController.class, ProjectController.class})
@Import({SecurityConfig.class, ApiExceptionHandler.class})
class ProjectAccessControllerTest {

  @Autowired MockMvc mvc;
  @MockBean ProjectAccessService service;
  @MockBean ProjectService projects;
  @MockBean JwtDecoder jwtDecoder;

  private final UUID manager = UUID.randomUUID();
  private final Project project =
      Project.create(
          manager, "Intranet", "New intranet", "DSI", LocalDate.of(2026, 9, 1), LocalDate.of(2027, 6, 30),
          VisibilityLevel.CONFIDENTIAL);

  private <T extends MockHttpServletRequestBuilder> T as(T request, String role) {
    request
        .with(jwt().jwt(j -> j.subject(manager.toString())).authorities(new SimpleGrantedAuthority("ROLE_" + role)))
        .contentType(MediaType.APPLICATION_JSON);
    return request;
  }

  @Test
  void theManagerSetsTheVisibilityLevel() throws Exception {
    when(service.changeVisibility(manager, project.getId(), VisibilityLevel.CONFIDENTIAL)).thenReturn(project);

    mvc.perform(as(patch("/api/projets/{id}", project.getId()), "PROJECT_MANAGER").content("{\"visibilityLevel\":\"CONFIDENTIAL\"}"))
        .andExpect(status().isOk())
        .andExpect(jsonPath("$.visibilityLevel").value("CONFIDENTIAL"));
  }

  @Test
  void anUnknownLevelIsRefused() throws Exception {
    mvc.perform(as(patch("/api/projets/{id}", project.getId()), "PROJECT_MANAGER").content("{\"visibilityLevel\":\"SECRET\"}"))
        .andExpect(status().isBadRequest());
  }

  @Test
  void aMissingLevelIsRefused() throws Exception {
    mvc.perform(as(patch("/api/projets/{id}", project.getId()), "PROJECT_MANAGER").content("{}"))
        .andExpect(status().isBadRequest());
  }

  @Test
  void anotherProjectManagerIsRefused() throws Exception {
    when(service.changeVisibility(any(), any(), any())).thenThrow(new ForbiddenActionException("not the manager"));

    mvc.perform(as(patch("/api/projets/{id}", project.getId()), "PROJECT_MANAGER").content("{\"visibilityLevel\":\"RESTRICTED\"}"))
        .andExpect(status().isForbidden());
  }

  @Test
  void aCollaboratorCannotChangeTheLevel() throws Exception {
    mvc.perform(as(patch("/api/projets/{id}", project.getId()), "COLLABORATOR").content("{\"visibilityLevel\":\"RESTRICTED\"}"))
        .andExpect(status().isForbidden());
  }

  @Test
  void anAdminCannotChangeTheLevel() throws Exception {
    mvc.perform(as(patch("/api/projets/{id}", project.getId()), "ADMIN").content("{\"visibilityLevel\":\"RESTRICTED\"}"))
        .andExpect(status().isForbidden());
  }

  @Test
  void theManagerNamesTheUsersOfAConfidentialProject() throws Exception {
    UUID collaborator = UUID.randomUUID();
    project.authorizeByName(manager, Set.of(collaborator));
    when(service.authorizeByName(eq(manager), eq(project.getId()), eq(Set.of(collaborator)))).thenReturn(project);

    mvc.perform(
            as(put("/api/projets/{id}/acces-confidentiel", project.getId()), "PROJECT_MANAGER")
                .content("{\"userIds\":[\"" + collaborator + "\"]}"))
        .andExpect(status().isOk())
        .andExpect(jsonPath("$.userIds[0]").value(collaborator.toString()));
  }

  @Test
  void aMissingListIsRefused() throws Exception {
    mvc.perform(as(put("/api/projets/{id}/acces-confidentiel", project.getId()), "PROJECT_MANAGER").content("{}"))
        .andExpect(status().isBadRequest());
  }

  @Test
  void aSchoolUserCannotOpenAnInternalPublicProject() throws Exception {
    mvc.perform(
            get("/api/projets/{id}", project.getId())
                .with(jwt().jwt(j -> j.subject(UUID.randomUUID().toString())).authorities(new SimpleGrantedAuthority("ROLE_SCHOOL"))))
        .andExpect(status().isForbidden());
  }
}
