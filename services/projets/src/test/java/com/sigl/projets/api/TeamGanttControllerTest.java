package com.sigl.projets.api;

import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.verifyNoInteractions;
import static org.mockito.Mockito.when;
import static org.springframework.security.test.web.servlet.request.SecurityMockMvcRequestPostProcessors.jwt;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

import com.sigl.projets.application.TeamGanttService;
import com.sigl.projets.application.TeamGanttService.Gantt;
import com.sigl.projets.domain.ForbiddenActionException;
import java.time.LocalDate;
import java.util.List;
import java.util.UUID;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.autoconfigure.web.servlet.WebMvcTest;
import org.springframework.boot.test.mock.mockito.MockBean;
import org.springframework.context.annotation.Import;
import org.springframework.security.core.authority.SimpleGrantedAuthority;
import org.springframework.security.oauth2.jwt.JwtDecoder;
import org.springframework.test.web.servlet.MockMvc;
import org.springframework.test.web.servlet.request.MockHttpServletRequestBuilder;

@WebMvcTest(TeamGanttController.class)
@Import({SecurityConfig.class, ApiExceptionHandler.class})
class TeamGanttControllerTest {

  @Autowired MockMvc mvc;
  @MockBean TeamGanttService service;
  @MockBean JwtDecoder jwtDecoder;

  private final UUID user = UUID.randomUUID();
  private final UUID project = UUID.randomUUID();

  private MockHttpServletRequestBuilder ganttAs(String role) {
    return get("/api/projets/" + project + "/charge")
        .with(jwt().jwt(j -> j.subject(user.toString())).authorities(new SimpleGrantedAuthority("ROLE_" + role)));
  }

  @Test
  void theManagerGetsTheChart() throws Exception {
    when(service.gantt(any(), any(), any(), any()))
        .thenReturn(new Gantt(project, LocalDate.of(2027, 1, 4), LocalDate.of(2027, 6, 30), List.of()));

    mvc.perform(ganttAs("PROJECT_MANAGER").param("debut", "2027-01-04").param("fin", "2027-06-30"))
        .andExpect(status().isOk())
        .andExpect(jsonPath("$.from").value("2027-01-04"));
    verify(service).gantt(user, project, LocalDate.of(2027, 1, 4), LocalDate.of(2027, 6, 30));
  }

  @Test
  void anotherManagerIsRefused() throws Exception {
    when(service.gantt(any(), any(), any(), any())).thenThrow(new ForbiddenActionException("not the manager"));

    mvc.perform(ganttAs("PROJECT_MANAGER")).andExpect(status().isForbidden());
  }

  @Test
  void otherRolesAreRefused() throws Exception {
    mvc.perform(ganttAs("COLLABORATOR")).andExpect(status().isForbidden());
    mvc.perform(ganttAs("MANAGEMENT")).andExpect(status().isForbidden());
    verifyNoInteractions(service);
  }
}
