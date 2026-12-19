package com.sigl.projets.api;

import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.eq;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.verifyNoInteractions;
import static org.mockito.Mockito.when;
import static org.springframework.security.test.web.servlet.request.SecurityMockMvcRequestPostProcessors.jwt;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

import com.sigl.projets.application.AssignmentDashboardService;
import com.sigl.projets.application.AssignmentDashboardService.Alert;
import com.sigl.projets.application.AssignmentDashboardService.AlertReason;
import com.sigl.projets.application.AssignmentDashboardService.ApprenticeLoad;
import com.sigl.projets.application.ProjectService.Viewer;
import com.sigl.projets.domain.InvalidRequestException;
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

@WebMvcTest(AssignmentDashboardController.class)
@Import({SecurityConfig.class, ApiExceptionHandler.class})
class AssignmentDashboardControllerTest {

  @Autowired MockMvc mvc;
  @MockBean AssignmentDashboardService service;
  @MockBean JwtDecoder jwtDecoder;

  private final UUID user = UUID.randomUUID();
  private static final LocalDate FROM = LocalDate.of(2027, 1, 1);
  private static final LocalDate TO = LocalDate.of(2027, 3, 31);

  private MockHttpServletRequestBuilder dashboardAs(String role) {
    return get("/api/projets/affectations/tableau-de-bord")
        .param("debut", "2027-01-01")
        .param("fin", "2027-03-31")
        .with(jwt().jwt(j -> j.subject(user.toString())).authorities(new SimpleGrantedAuthority("ROLE_" + role)));
  }

  @Test
  void hrSeesTheLoadsAndAlerts() throws Exception {
    UUID apprentice = UUID.randomUUID();
    when(service.dashboard(any(), eq(FROM), eq(TO)))
        .thenReturn(List.of(new ApprenticeLoad(apprentice, List.of(), 100, List.of(new Alert(AlertReason.FULL_LOAD, null, null, null)))));

    mvc.perform(dashboardAs("HR"))
        .andExpect(status().isOk())
        .andExpect(jsonPath("$[0].apprenticeId").value(apprentice.toString()))
        .andExpect(jsonPath("$[0].totalRate").value(100))
        .andExpect(jsonPath("$[0].alerts[0].reason").value("FULL_LOAD"));
    verify(service).dashboard(new Viewer(user, false, false), FROM, TO);
  }

  @Test
  void theManagementIsMarkedForRuleR8() throws Exception {
    when(service.dashboard(any(), any(), any())).thenReturn(List.of());

    mvc.perform(dashboardAs("MANAGEMENT")).andExpect(status().isOk());

    verify(service).dashboard(new Viewer(user, true, false), FROM, TO);
  }

  @Test
  void anAdminMayOpenIt() throws Exception {
    when(service.dashboard(any(), any(), any())).thenReturn(List.of());

    mvc.perform(dashboardAs("ADMIN")).andExpect(status().isOk());
  }

  @Test
  void otherRolesAreRefused() throws Exception {
    for (String role : List.of("PROJECT_MANAGER", "MASTER", "COLLABORATOR", "APPRENTICE", "SCHOOL")) {
      mvc.perform(dashboardAs(role)).andExpect(status().isForbidden());
    }
    verifyNoInteractions(service);
  }

  @Test
  void anInvalidPeriodIsABadRequest() throws Exception {
    when(service.dashboard(any(), any(), any())).thenThrow(new InvalidRequestException("debut after fin"));

    mvc.perform(dashboardAs("HR")).andExpect(status().isBadRequest());
  }

  @Test
  void bothDatesAreRequired() throws Exception {
    mvc.perform(
            get("/api/projets/affectations/tableau-de-bord")
                .param("debut", "2027-01-01")
                .with(jwt().jwt(j -> j.subject(user.toString())).authorities(new SimpleGrantedAuthority("ROLE_HR"))))
        .andExpect(status().isBadRequest());
  }
}
