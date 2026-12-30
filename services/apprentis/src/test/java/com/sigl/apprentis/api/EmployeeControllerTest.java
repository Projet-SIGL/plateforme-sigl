package com.sigl.apprentis.api;

import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.eq;
import static org.mockito.Mockito.verifyNoInteractions;
import static org.mockito.Mockito.when;
import static org.springframework.security.test.web.servlet.request.SecurityMockMvcRequestPostProcessors.jwt;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

import com.sigl.apprentis.application.EmployeeNameService;
import com.sigl.apprentis.domain.EmployeeName;
import com.sigl.apprentis.domain.ServiceUnavailableException;
import java.util.List;
import java.util.Set;
import java.util.UUID;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.ValueSource;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.autoconfigure.web.servlet.WebMvcTest;
import org.springframework.boot.test.mock.mockito.MockBean;
import org.springframework.context.annotation.Import;
import org.springframework.security.core.authority.SimpleGrantedAuthority;
import org.springframework.security.oauth2.jwt.JwtDecoder;
import org.springframework.test.web.servlet.MockMvc;

@WebMvcTest(EmployeeController.class)
@Import({SecurityConfig.class, ApiExceptionHandler.class})
class EmployeeControllerTest {

  private static final UUID ALICE = UUID.fromString("00000000-0000-0000-0000-00000000000a");
  private static final UUID BOB = UUID.fromString("00000000-0000-0000-0000-00000000000b");

  @Autowired MockMvc mvc;
  @MockBean EmployeeNameService service;
  @MockBean JwtDecoder jwtDecoder;

  @Test
  void requiresAToken() throws Exception {
    mvc.perform(get("/api/employes").param("userIds", ALICE.toString()))
        .andExpect(status().isUnauthorized());
  }

  @Test
  void theSchoolCannotReadEmployeeNames() throws Exception {
    mvc.perform(
            get("/api/employes")
                .param("userIds", ALICE.toString())
                .with(jwt().authorities(new SimpleGrantedAuthority("ROLE_SCHOOL"))))
        .andExpect(status().isForbidden());
    verifyNoInteractions(service);
  }

  @ParameterizedTest
  @ValueSource(
      strings = {"ADMIN", "HR", "MANAGEMENT", "PROJECT_MANAGER", "APPRENTICE", "MASTER", "COLLABORATOR"})
  void everyInternalProfileReadsNamesInTheServiceOrder(String role) throws Exception {
    when(service.namesOf(eq(Set.of(ALICE, BOB))))
        .thenReturn(
            List.of(new EmployeeName(BOB, "Bob", "Martin"), new EmployeeName(ALICE, "Alice", null)));

    mvc.perform(
            get("/api/employes")
                .param("userIds", ALICE + "," + BOB)
                .with(jwt().authorities(new SimpleGrantedAuthority("ROLE_" + role))))
        .andExpect(status().isOk())
        .andExpect(jsonPath("$.length()").value(2))
        .andExpect(jsonPath("$[0].userId").value(BOB.toString()))
        .andExpect(jsonPath("$[0].firstName").value("Bob"))
        .andExpect(jsonPath("$[0].lastName").value("Martin"))
        .andExpect(jsonPath("$[1].lastName").doesNotExist());
  }

  @Test
  void rejectsAMalformedId() throws Exception {
    mvc.perform(
            get("/api/employes")
                .param("userIds", "not-a-uuid")
                .with(jwt().authorities(new SimpleGrantedAuthority("ROLE_COLLABORATOR"))))
        .andExpect(status().isBadRequest());
  }

  @Test
  void rejectsAMissingIdList() throws Exception {
    mvc.perform(get("/api/employes").with(jwt().authorities(new SimpleGrantedAuthority("ROLE_HR"))))
        .andExpect(status().isBadRequest());
  }

  @Test
  void answers503WhenTheDirectoryIsDown() throws Exception {
    when(service.namesOf(any()))
        .thenThrow(new ServiceUnavailableException("down", new RuntimeException()));

    mvc.perform(
            get("/api/employes")
                .param("userIds", ALICE.toString())
                .with(jwt().authorities(new SimpleGrantedAuthority("ROLE_HR"))))
        .andExpect(status().isServiceUnavailable());
  }
}
