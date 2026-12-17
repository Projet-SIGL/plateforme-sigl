package com.sigl.appreciations.api;

import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.when;
import static org.springframework.security.test.web.servlet.request.SecurityMockMvcRequestPostProcessors.jwt;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

import com.sigl.appreciations.application.AppraisalService;
import com.sigl.appreciations.domain.Appraisal;
import com.sigl.appreciations.domain.ForbiddenActionException;
import com.sigl.appreciations.domain.IllegalTransitionException;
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
import org.springframework.test.web.servlet.request.RequestPostProcessor;

@WebMvcTest(AppraisalController.class)
@Import({SecurityConfig.class, ApiExceptionHandler.class})
class AppraisalControllerTest {

  @Autowired MockMvc mvc;
  @MockBean AppraisalService service;
  @MockBean JwtDecoder jwtDecoder;

  private final UUID author = UUID.randomUUID();
  private final String body =
      "{\"apprenticeId\":\"%s\",\"projectId\":\"%s\",\"period\":\"2030-S1\"}"
          .formatted(UUID.randomUUID(), UUID.randomUUID());

  private RequestPostProcessor as(String role) {
    return jwt()
        .jwt(j -> j.subject(author.toString()))
        .authorities(new SimpleGrantedAuthority("ROLE_" + role));
  }

  @Test
  void requiresAToken() throws Exception {
    mvc.perform(post("/api/appreciations").contentType(MediaType.APPLICATION_JSON).content(body))
        .andExpect(status().isUnauthorized());
  }

  @Test
  void refusesAnApprenticeEvenWithAValidToken() throws Exception {
    mvc.perform(
            post("/api/appreciations")
                .with(as("APPRENTICE"))
                .contentType(MediaType.APPLICATION_JSON)
                .content(body))
        .andExpect(status().isForbidden());
  }

  @Test
  void createsADraft() throws Exception {
    when(service.createDraft(any(), any()))
        .thenReturn(Appraisal.draft(UUID.randomUUID(), UUID.randomUUID(), author, "2030-S1"));

    mvc.perform(
            post("/api/appreciations")
                .with(as("PROJECT_MANAGER"))
                .contentType(MediaType.APPLICATION_JSON)
                .content(body))
        .andExpect(status().isCreated())
        .andExpect(jsonPath("$.status").value("DRAFT"));
  }

  @Test
  void answers403WhenTheRoleIsNotEnoughForR3() throws Exception {
    when(service.createDraft(any(), any())).thenThrow(new ForbiddenActionException("R3"));

    mvc.perform(
            post("/api/appreciations")
                .with(as("MASTER"))
                .contentType(MediaType.APPLICATION_JSON)
                .content(body))
        .andExpect(status().isForbidden());
  }

  @Test
  void rejectsAnInvalidBody() throws Exception {
    mvc.perform(
            post("/api/appreciations")
                .with(as("MASTER"))
                .contentType(MediaType.APPLICATION_JSON)
                .content("{\"period\":\"\"}"))
        .andExpect(status().isBadRequest());
  }

  @Test
  void answers409OnAForbiddenTransition() throws Exception {
    when(service.submit(any(), any())).thenThrow(new IllegalTransitionException("already submitted"));

    mvc.perform(post("/api/appreciations/" + UUID.randomUUID() + "/soumission").with(as("MASTER")))
        .andExpect(status().isConflict());
  }

  @Test
  void aMasterRequestsACorrection() throws Exception {
    when(service.requestCorrection(any(), any()))
        .thenReturn(Appraisal.draft(UUID.randomUUID(), UUID.randomUUID(), author, "2030-S1"));

    mvc.perform(post("/api/appreciations/" + UUID.randomUUID() + "/correction").with(as("MASTER")))
        .andExpect(status().isOk());
  }

  @Test
  void onlyAMasterRequestsACorrection() throws Exception {
    for (String role : new String[] {"HR", "ADMIN", "PROJECT_MANAGER", "APPRENTICE"}) {
      mvc.perform(post("/api/appreciations/" + UUID.randomUUID() + "/correction").with(as(role)))
          .andExpect(status().isForbidden());
    }
  }

  @Test
  void aCorrectionOnANonSubmittedAppraisalIs409() throws Exception {
    when(service.requestCorrection(any(), any())).thenThrow(new IllegalTransitionException("no"));

    mvc.perform(post("/api/appreciations/" + UUID.randomUUID() + "/correction").with(as("MASTER")))
        .andExpect(status().isConflict());
  }

  @Test
  void aCorrectionByTheWrongMasterIs403() throws Exception {
    when(service.requestCorrection(any(), any())).thenThrow(new ForbiddenActionException("no"));

    mvc.perform(post("/api/appreciations/" + UUID.randomUUID() + "/correction").with(as("MASTER")))
        .andExpect(status().isForbidden());
  }

  @Test
  void anApprenticeListsHisAppraisals() throws Exception {
    when(service.listOwnValidated(any(), any()))
        .thenReturn(
            java.util.List.of(
                Appraisal.draft(UUID.randomUUID(), UUID.randomUUID(), author, "2030-S1")));

    mvc.perform(
            get("/api/appreciations").param("apprenti", UUID.randomUUID().toString()).with(as("APPRENTICE")))
        .andExpect(status().isOk());
  }

  @Test
  void listingIsForbiddenToEveryoneButTheApprentice() throws Exception {
    for (String role : new String[] {"HR", "ADMIN", "MASTER", "PROJECT_MANAGER", "SCHOOL"}) {
      mvc.perform(
              get("/api/appreciations").param("apprenti", UUID.randomUUID().toString()).with(as(role)))
          .andExpect(status().isForbidden());
    }
  }

  @Test
  void listingSomeoneElsesAppraisalsIs403() throws Exception {
    when(service.listOwnValidated(any(), any())).thenThrow(new ForbiddenActionException("no"));

    mvc.perform(
            get("/api/appreciations").param("apprenti", UUID.randomUUID().toString()).with(as("APPRENTICE")))
        .andExpect(status().isForbidden());
  }
}
