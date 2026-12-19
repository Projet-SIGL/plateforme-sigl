package com.sigl.projets.api;

import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.verifyNoInteractions;
import static org.mockito.Mockito.when;
import static org.springframework.security.test.web.servlet.request.SecurityMockMvcRequestPostProcessors.jwt;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

import com.sigl.projets.application.ProjectService.Viewer;
import com.sigl.projets.application.WorkloadService;
import com.sigl.projets.application.WorkloadService.PersonLoad;
import com.sigl.projets.application.WorkloadService.Workload;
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

@WebMvcTest(WorkloadController.class)
@Import({SecurityConfig.class, ApiExceptionHandler.class})
class WorkloadControllerTest {

  @Autowired MockMvc mvc;
  @MockBean WorkloadService service;
  @MockBean JwtDecoder jwtDecoder;

  private final UUID user = UUID.randomUUID();
  private static final LocalDate FROM = LocalDate.of(2027, 1, 1);
  private static final LocalDate TO = LocalDate.of(2027, 3, 31);

  private MockHttpServletRequestBuilder workloadAs(String role) {
    return get("/api/projets/charge")
        .param("debut", "2027-01-01")
        .param("fin", "2027-03-31")
        .with(jwt().jwt(j -> j.subject(user.toString())).authorities(new SimpleGrantedAuthority("ROLE_" + role)));
  }

  @Test
  void theManagementReadsTheWorkloadWithRuleR8() throws Exception {
    UUID apprentice = UUID.randomUUID();
    when(service.workload(any(), any(), any()))
        .thenReturn(new Workload(List.of(new PersonLoad(apprentice, 110, true)), List.of()));

    mvc.perform(workloadAs("MANAGEMENT"))
        .andExpect(status().isOk())
        .andExpect(jsonPath("$.apprentices[0].totalRate").value(110))
        .andExpect(jsonPath("$.apprentices[0].overloaded").value(true));
    verify(service).workload(new Viewer(user, true, false), FROM, TO);
  }

  @Test
  void hrAndAdminsMayOpenIt() throws Exception {
    when(service.workload(any(), any(), any())).thenReturn(new Workload(List.of(), List.of()));

    mvc.perform(workloadAs("HR")).andExpect(status().isOk());
    mvc.perform(workloadAs("ADMIN")).andExpect(status().isOk());
  }

  @Test
  void otherRolesAreRefused() throws Exception {
    mvc.perform(workloadAs("PROJECT_MANAGER")).andExpect(status().isForbidden());
    verifyNoInteractions(service);
  }

  @Test
  void thePeriodIsRequired() throws Exception {
    mvc.perform(
            get("/api/projets/charge")
                .with(jwt().jwt(j -> j.subject(user.toString())).authorities(new SimpleGrantedAuthority("ROLE_HR"))))
        .andExpect(status().isBadRequest());
  }
}
