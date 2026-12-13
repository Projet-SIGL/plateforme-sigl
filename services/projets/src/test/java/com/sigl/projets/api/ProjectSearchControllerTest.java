package com.sigl.projets.api;

import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.verifyNoInteractions;
import static org.mockito.Mockito.when;
import static org.springframework.security.test.web.servlet.request.SecurityMockMvcRequestPostProcessors.jwt;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

import com.sigl.projets.application.ProjectService;
import com.sigl.projets.application.ProjectService.ProjectDetails;
import com.sigl.projets.application.ProjectService.ProjectFilter;
import com.sigl.projets.application.ProjectService.TeamView;
import com.sigl.projets.application.ProjectService.Viewer;
import com.sigl.projets.domain.ForbiddenActionException;
import com.sigl.projets.domain.Milestone;
import com.sigl.projets.domain.Project;
import com.sigl.projets.domain.ProjectStatus;
import com.sigl.projets.domain.VisibilityLevel;
import java.time.LocalDate;
import java.util.Arrays;
import java.util.List;
import java.util.Set;
import java.util.UUID;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.autoconfigure.web.servlet.WebMvcTest;
import org.springframework.boot.test.mock.mockito.MockBean;
import org.springframework.context.annotation.Import;
import org.springframework.security.core.GrantedAuthority;
import org.springframework.security.core.authority.SimpleGrantedAuthority;
import org.springframework.security.oauth2.jwt.JwtDecoder;
import org.springframework.test.web.servlet.MockMvc;
import org.springframework.test.web.servlet.request.MockHttpServletRequestBuilder;

/** Story L01: search and direct access, rules R7 and R8 at the API level. */
@WebMvcTest(ProjectController.class)
@Import({SecurityConfig.class, ApiExceptionHandler.class})
class ProjectSearchControllerTest {

  @Autowired MockMvc mvc;
  @MockBean ProjectService service;
  @MockBean JwtDecoder jwtDecoder;

  private final UUID user = UUID.randomUUID();

  private MockHttpServletRequestBuilder as(MockHttpServletRequestBuilder request, String... roles) {
    GrantedAuthority[] authorities =
        Arrays.stream(roles)
            .map(r -> new SimpleGrantedAuthority("ROLE_" + r))
            .toArray(GrantedAuthority[]::new);
    return request.with(jwt().jwt(j -> j.subject(user.toString())).authorities(authorities));
  }

  private static Project project(String name) {
    return Project.create(
        UUID.randomUUID(), name, "New intranet", "IT department", LocalDate.of(2030, 4, 1),
        LocalDate.of(2030, 6, 30), VisibilityLevel.INTERNAL_PUBLIC);
  }

  @Test
  void requiresAToken() throws Exception {
    mvc.perform(get("/api/projets")).andExpect(status().isUnauthorized());
  }

  @Test
  void aCollaboratorSearchesTheProjects() throws Exception {
    when(service.search(new Viewer(user, false, false), new ProjectFilter("intranet", null, null)))
        .thenReturn(List.of(project("Intranet")));

    mvc.perform(as(get("/api/projets").param("recherche", "intranet"), "COLLABORATOR"))
        .andExpect(status().isOk())
        .andExpect(jsonPath("$.length()").value(1))
        .andExpect(jsonPath("$[0].name").value("Intranet"))
        .andExpect(jsonPath("$[0].visibilityLevel").value("INTERNAL_PUBLIC"));
  }

  @Test
  void theStateAndVisibilityFiltersArePassedOn() throws Exception {
    mvc.perform(
            as(
                get("/api/projets").param("etat", "IN_PROGRESS").param("visibilite", "RESTRICTED"),
                "COLLABORATOR"))
        .andExpect(status().isOk());
    verify(service)
        .search(
            new Viewer(user, false, false),
            new ProjectFilter(null, ProjectStatus.IN_PROGRESS, VisibilityLevel.RESTRICTED));
  }

  @Test
  void anUnknownStateAnswers400() throws Exception {
    mvc.perform(as(get("/api/projets").param("etat", "FINISHED"), "COLLABORATOR"))
        .andExpect(status().isBadRequest());
    verifyNoInteractions(service);
  }

  @Test
  void theManagementRoleIsPassedToTheVisibilityFilter() throws Exception {
    mvc.perform(as(get("/api/projets"), "MANAGEMENT")).andExpect(status().isOk());
    verify(service).search(new Viewer(user, true, false), new ProjectFilter(null, null, null));
  }

  @Test
  void anUnknownVisibilityLevelAnswers400() throws Exception {
    mvc.perform(as(get("/api/projets").param("visibilite", "SECRET"), "COLLABORATOR"))
        .andExpect(status().isBadRequest());
    verifyNoInteractions(service);
  }

  @Test
  void theMasterRoleIsPassedToTheVisibilityFilter() throws Exception {
    mvc.perform(as(get("/api/projets"), "MASTER")).andExpect(status().isOk());
    verify(service).search(new Viewer(user, false, true), new ProjectFilter(null, null, null));
  }

  @Test
  void aSchoolUserCannotSearchProjects() throws Exception {
    mvc.perform(as(get("/api/projets").param("recherche", "intranet"), "SCHOOL"))
        .andExpect(status().isForbidden());
    verifyNoInteractions(service);
  }

  @Test
  void aSchoolContactWithAnotherRoleKeepsThatRoleAccess() throws Exception {
    mvc.perform(as(get("/api/projets"), "SCHOOL", "COLLABORATOR")).andExpect(status().isOk());
  }

  @Test
  void aSchoolUserCannotOpenAProject() throws Exception {
    mvc.perform(as(get("/api/projets/" + UUID.randomUUID()), "SCHOOL"))
        .andExpect(status().isForbidden());
    verifyNoInteractions(service);
  }

  @Test
  void aHiddenProjectAnswers403WithoutRevealingIt() throws Exception {
    UUID hidden = UUID.randomUUID();
    when(service.details(new Viewer(user, false, false), hidden))
        .thenThrow(new ForbiddenActionException("You do not have access to this project"));

    mvc.perform(as(get("/api/projets/" + hidden), "COLLABORATOR"))
        .andExpect(status().isForbidden())
        .andExpect(jsonPath("$.detail").value("You do not have access to this project"))
        .andExpect(jsonPath("$.project").doesNotExist())
        .andExpect(jsonPath("$.name").doesNotExist());
  }

  @Test
  void aVisibleProjectComesWithItsTeamsAndMilestones() throws Exception {
    Project project = project("Intranet");
    UUID member = UUID.randomUUID();
    Milestone milestone = Milestone.plan(project, "Kick-off", LocalDate.of(2030, 4, 15));
    when(service.details(new Viewer(user, false, false), project.getId()))
        .thenReturn(
            new ProjectDetails(
                project,
                List.of(new TeamView(UUID.randomUUID(), "Back-end", Set.of(member))),
                List.of(milestone)));

    mvc.perform(as(get("/api/projets/" + project.getId()), "COLLABORATOR"))
        .andExpect(status().isOk())
        .andExpect(jsonPath("$.project.name").value("Intranet"))
        .andExpect(jsonPath("$.teams[0].memberIds[0]").value(member.toString()))
        .andExpect(jsonPath("$.milestones[0].label").value("Kick-off"))
        .andExpect(jsonPath("$.milestones[0].dueDate").value("2030-04-15"));
  }
}
