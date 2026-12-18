package com.sigl.apprentis.api;

import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.when;
import static org.springframework.security.test.web.servlet.request.SecurityMockMvcRequestPostProcessors.jwt;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.put;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.header;
import static org.mockito.ArgumentMatchers.eq;
import static org.mockito.Mockito.verifyNoInteractions;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

import com.sigl.apprentis.application.ApprenticeRegistrationService;
import com.sigl.apprentis.application.ApprenticeService;
import com.sigl.apprentis.domain.AlreadyExistsException;
import com.sigl.apprentis.domain.Apprentice;
import java.time.LocalDate;
import com.sigl.apprentis.domain.IllegalTransitionException;
import com.sigl.apprentis.domain.InvalidRequestException;
import com.sigl.apprentis.domain.NotFoundException;
import com.sigl.apprentis.domain.ServiceUnavailableException;
import org.springframework.http.MediaType;
import org.springframework.test.web.servlet.request.MockHttpServletRequestBuilder;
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

@WebMvcTest(ApprenticeController.class)
@Import({SecurityConfig.class, ApiExceptionHandler.class})
class ApprenticeControllerTest {

  @Autowired MockMvc mvc;
  @MockBean ApprenticeService service;
  @MockBean ApprenticeRegistrationService registration;
  @MockBean JwtDecoder jwtDecoder;

  @Test
  void requiresAToken() throws Exception {
    mvc.perform(get("/api/apprentis")).andExpect(status().isUnauthorized());
  }

  @Test
  void anApprenticeCannotListTheFiles() throws Exception {
    mvc.perform(
            get("/api/apprentis")
                .with(jwt().authorities(new SimpleGrantedAuthority("ROLE_APPRENTICE"))))
        .andExpect(status().isForbidden());
  }

  @Test
  void aSchoolContactListsThroughTheService() throws Exception {
    when(service.search(any(), any()))
        .thenReturn(List.of(new Apprentice("Alice", UUID.randomUUID(), null)));

    mvc.perform(
            get("/api/apprentis")
                .param("recherche", "al")
                .with(
                    jwt()
                        .jwt(j -> j.subject(UUID.randomUUID().toString()).claim("school_id", UUID.randomUUID().toString()))
                        .authorities(new SimpleGrantedAuthority("ROLE_SCHOOL"))))
        .andExpect(status().isOk())
        .andExpect(jsonPath("$[0].name").value("Alice"));
  }

  @Test
  void hrListsWithoutSchool() throws Exception {
    when(service.search(any(), any())).thenReturn(List.of());

    mvc.perform(
            get("/api/apprentis")
                .with(jwt().jwt(j -> j.subject(UUID.randomUUID().toString())).authorities(new SimpleGrantedAuthority("ROLE_HR"))))
        .andExpect(status().isOk());
  }

  private static MockHttpServletRequestBuilder assignMaster(UUID apprentice, String body) {
    return put("/api/apprentis/{id}/maitre", apprentice).contentType(MediaType.APPLICATION_JSON).content(body);
  }

  private static String masterBody(UUID master) {
    return "{\"userId\":\"" + master + "\"}";
  }

  @Test
  void hrDesignatesTheMaster() throws Exception {
    UUID master = UUID.randomUUID();
    Apprentice alice = new Apprentice("Alice", UUID.randomUUID(), master);
    when(service.assignMaster(eq(alice.getId()), eq(master))).thenReturn(alice);

    mvc.perform(
            assignMaster(alice.getId(), masterBody(master))
                .with(jwt().authorities(new SimpleGrantedAuthority("ROLE_HR"))))
        .andExpect(status().isOk())
        .andExpect(jsonPath("$.masterId").value(master.toString()));
  }

  @Test
  void onlyHrDesignatesTheMaster() throws Exception {
    for (String role : new String[] {"ROLE_MASTER", "ROLE_ADMIN", "ROLE_SCHOOL", "ROLE_APPRENTICE"}) {
      mvc.perform(
              assignMaster(UUID.randomUUID(), masterBody(UUID.randomUUID()))
                  .with(jwt().authorities(new SimpleGrantedAuthority(role))))
          .andExpect(status().isForbidden());
    }
    verifyNoInteractions(service);
  }

  @Test
  void theMasterAccountIsRequired() throws Exception {
    mvc.perform(assignMaster(UUID.randomUUID(), "{}").with(jwt().authorities(new SimpleGrantedAuthority("ROLE_HR"))))
        .andExpect(status().isBadRequest());
    verifyNoInteractions(service);
  }

  @Test
  void aPersonWhoIsNotAnEmployeeIsABadRequest() throws Exception {
    when(service.assignMaster(any(), any())).thenThrow(new InvalidRequestException("not a master"));

    mvc.perform(
            assignMaster(UUID.randomUUID(), masterBody(UUID.randomUUID()))
                .with(jwt().authorities(new SimpleGrantedAuthority("ROLE_HR"))))
        .andExpect(status().isBadRequest());
  }

  @Test
  void anUnknownApprenticeIsNotFound() throws Exception {
    when(service.assignMaster(any(), any())).thenThrow(new NotFoundException("Apprentice not found"));

    mvc.perform(
            assignMaster(UUID.randomUUID(), masterBody(UUID.randomUUID()))
                .with(jwt().authorities(new SimpleGrantedAuthority("ROLE_HR"))))
        .andExpect(status().isNotFound());
  }

  @Test
  void anArchivedFileIsAConflict() throws Exception {
    when(service.assignMaster(any(), any())).thenThrow(new IllegalTransitionException("archived"));

    mvc.perform(
            assignMaster(UUID.randomUUID(), masterBody(UUID.randomUUID()))
                .with(jwt().authorities(new SimpleGrantedAuthority("ROLE_HR"))))
        .andExpect(status().isConflict());
  }

  @Test
  void anUnreachableDirectoryIsServiceUnavailable() throws Exception {
    when(service.assignMaster(any(), any())).thenThrow(new ServiceUnavailableException("down", null));

    mvc.perform(
            assignMaster(UUID.randomUUID(), masterBody(UUID.randomUUID()))
                .with(jwt().authorities(new SimpleGrantedAuthority("ROLE_HR"))))
        .andExpect(status().isServiceUnavailable());
  }

  private static final String CAMILLE =
      "{\"userId\":\"" + UUID.randomUUID() + "\",\"firstName\":\"Camille\",\"lastName\":\"Martin\",\"email\":\"camille.martin@sigl.test\","
          + "\"contractStartDate\":\"2030-01-01\",\"contractEndDate\":\"2030-12-31\","
          + "\"hostDepartment\":\"DSI\",\"schoolId\":\"" + UUID.randomUUID()
          + "\",\"masterId\":\"" + UUID.randomUUID() + "\"}";

  private static MockHttpServletRequestBuilder registerApprentice(String body) {
    return post("/api/apprentis").contentType(MediaType.APPLICATION_JSON).content(body);
  }

  @Test
  void hrRegistersAnApprentice() throws Exception {
    Apprentice camille =
        Apprentice.register(
            "Camille Martin", "camille.martin@sigl.test", LocalDate.of(2030, 1, 1), LocalDate.of(2030, 12, 31),
            "DSI", UUID.randomUUID(), UUID.randomUUID(), UUID.randomUUID());
    when(registration.register(any())).thenReturn(camille);

    mvc.perform(registerApprentice(CAMILLE).with(jwt().authorities(new SimpleGrantedAuthority("ROLE_HR"))))
        .andExpect(status().isCreated())
        .andExpect(header().string("Location", "/api/apprentis/" + camille.getId()))
        .andExpect(jsonPath("$.email").value("camille.martin@sigl.test"))
        .andExpect(jsonPath("$.contractEndDate").value("2030-12-31"))
        .andExpect(jsonPath("$.userId").value(camille.getUserId().toString()));
  }

  @Test
  void onlyHrRegistersAnApprentice() throws Exception {
    for (String role : new String[] {"ROLE_ADMIN", "ROLE_MASTER", "ROLE_SCHOOL", "ROLE_MANAGEMENT"}) {
      mvc.perform(registerApprentice(CAMILLE).with(jwt().authorities(new SimpleGrantedAuthority(role))))
          .andExpect(status().isForbidden());
    }
    verifyNoInteractions(registration);
  }

  @Test
  void aMissingFieldIsABadRequest() throws Exception {
    String withoutDates = CAMILLE.replace("\"contractStartDate\":\"2030-01-01\",", "");
    mvc.perform(registerApprentice(withoutDates).with(jwt().authorities(new SimpleGrantedAuthority("ROLE_HR"))))
        .andExpect(status().isBadRequest());
    verifyNoInteractions(registration);
  }

  @Test
  void theAccountIsRequired() throws Exception {
    String withoutAccount = CAMILLE.replaceFirst("\"userId\":\"[0-9a-f-]+\",", "");
    mvc.perform(registerApprentice(withoutAccount).with(jwt().authorities(new SimpleGrantedAuthority("ROLE_HR"))))
        .andExpect(status().isBadRequest());
    verifyNoInteractions(registration);
  }

  @Test
  void aUsedEmailIsAConflict() throws Exception {
    when(registration.register(any())).thenThrow(new AlreadyExistsException("used"));

    mvc.perform(registerApprentice(CAMILLE).with(jwt().authorities(new SimpleGrantedAuthority("ROLE_HR"))))
        .andExpect(status().isConflict());
  }

  @Test
  void anUnreachableKeycloakIsServiceUnavailable() throws Exception {
    when(registration.register(any())).thenThrow(new ServiceUnavailableException("down", null));

    mvc.perform(registerApprentice(CAMILLE).with(jwt().authorities(new SimpleGrantedAuthority("ROLE_HR"))))
        .andExpect(status().isServiceUnavailable());
  }
}
