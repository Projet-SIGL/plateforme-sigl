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

import com.sigl.projets.application.PortfolioService;
import com.sigl.projets.application.PortfolioService.Portfolio;
import com.sigl.projets.application.ProjectService.Viewer;
import com.sigl.projets.domain.ProjectStatus;
import java.time.LocalDate;
import java.util.List;
import java.util.Map;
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

@WebMvcTest(PortfolioController.class)
@Import({SecurityConfig.class, ApiExceptionHandler.class})
class PortfolioControllerTest {

  @Autowired MockMvc mvc;
  @MockBean PortfolioService service;
  @MockBean JwtDecoder jwtDecoder;

  private final UUID user = UUID.randomUUID();

  private MockHttpServletRequestBuilder portfolioAs(String role) {
    return get("/api/projets/portefeuille")
        .with(jwt().jwt(j -> j.subject(user.toString())).authorities(new SimpleGrantedAuthority("ROLE_" + role)));
  }

  private static Portfolio empty() {
    return new Portfolio(Map.of(ProjectStatus.IN_PROGRESS, 3L), List.of(), List.of(), null, null);
  }

  @Test
  void theManagementReadsThePortfolioWithRuleR8() throws Exception {
    when(service.portfolio(any(), any(), any(), any())).thenReturn(empty());

    mvc.perform(portfolioAs("MANAGEMENT"))
        .andExpect(status().isOk())
        .andExpect(jsonPath("$.projectsByStatus.IN_PROGRESS").value(3));
    verify(service).portfolio(eq(new Viewer(user, true, false)), any(), eq(null), eq(null));
  }

  @Test
  void passesTheAlertsPeriod() throws Exception {
    when(service.portfolio(any(), any(), any(), any())).thenReturn(empty());

    mvc.perform(portfolioAs("HR").param("debut", "2027-01-01").param("fin", "2027-03-31"))
        .andExpect(status().isOk());
    verify(service)
        .portfolio(eq(new Viewer(user, false, false)), any(), eq(LocalDate.of(2027, 1, 1)), eq(LocalDate.of(2027, 3, 31)));
  }

  @Test
  void anAdminMayOpenIt() throws Exception {
    when(service.portfolio(any(), any(), any(), any())).thenReturn(empty());

    mvc.perform(portfolioAs("ADMIN")).andExpect(status().isOk());
  }

  @Test
  void otherRolesAreRefused() throws Exception {
    mvc.perform(portfolioAs("PROJECT_MANAGER")).andExpect(status().isForbidden());
    mvc.perform(portfolioAs("APPRENTICE")).andExpect(status().isForbidden());
    verifyNoInteractions(service);
  }
}
