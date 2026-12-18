package com.sigl.apprentis.api;

import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.eq;
import static org.mockito.Mockito.when;
import static org.springframework.security.test.web.servlet.request.SecurityMockMvcRequestPostProcessors.jwt;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.patch;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

import com.sigl.apprentis.application.ApprenticeProfileService;
import com.sigl.apprentis.domain.Apprentice;
import com.sigl.apprentis.domain.ForbiddenActionException;
import com.sigl.apprentis.domain.InvalidRequestException;
import com.sigl.apprentis.domain.NotFoundException;
import java.util.List;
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

@WebMvcTest(ApprenticeProfileController.class)
@Import({SecurityConfig.class, ApiExceptionHandler.class})
class ApprenticeProfileControllerTest {

  private static final String BODY = "{\"skills\":[\"Java\"],\"technologies\":[\"React\"]}";

  @Autowired MockMvc mvc;
  @MockBean ApprenticeProfileService service;
  @MockBean JwtDecoder jwtDecoder;

  private final UUID account = UUID.randomUUID();
  private final Apprentice alice = new Apprentice("Alice", UUID.randomUUID(), null, account);

  private MockHttpServletRequestBuilder completeProfile(String role, String body) {
    return patch("/api/apprentis/{id}/profil", alice.getId())
        .contentType(MediaType.APPLICATION_JSON)
        .content(body)
        .with(jwt().jwt(j -> j.subject(account.toString())).authorities(new SimpleGrantedAuthority(role)));
  }

  @Test
  void theApprenticeCompletesTheirProfile() throws Exception {
    alice.completeProfile(List.of("Java"), List.of("React"));
    when(service.complete(eq(alice.getId()), eq(account), eq(List.of("Java")), eq(List.of("React"))))
        .thenReturn(alice);

    mvc.perform(completeProfile("ROLE_APPRENTICE", BODY))
        .andExpect(status().isOk())
        .andExpect(jsonPath("$.apprenticeId").value(alice.getId().toString()))
        .andExpect(jsonPath("$.skills[0]").value("Java"))
        .andExpect(jsonPath("$.technologies[0]").value("React"));
  }

  @Test
  void theApprenticeReadsTheirProfileAgain() throws Exception {
    alice.completeProfile(List.of("Java"), List.of("React"));
    when(service.read(alice.getId(), account)).thenReturn(alice);

    mvc.perform(
            get("/api/apprentis/{id}/profil", alice.getId())
                .with(jwt().jwt(j -> j.subject(account.toString())).authorities(new SimpleGrantedAuthority("ROLE_APPRENTICE"))))
        .andExpect(status().isOk())
        .andExpect(jsonPath("$.skills[0]").value("Java"));
  }

  @Test
  void anotherApprenticeIsRefused() throws Exception {
    when(service.complete(any(), any(), any(), any())).thenThrow(new ForbiddenActionException("not yours"));

    mvc.perform(completeProfile("ROLE_APPRENTICE", BODY)).andExpect(status().isForbidden());
  }

  @Test
  void anInvalidEntryIsRefused() throws Exception {
    when(service.complete(any(), any(), any(), any())).thenThrow(new InvalidRequestException("blank"));

    mvc.perform(completeProfile("ROLE_APPRENTICE", "{\"skills\":[\" \"]}")).andExpect(status().isBadRequest());
  }

  @Test
  void aMalformedBodyIsRefused() throws Exception {
    mvc.perform(completeProfile("ROLE_APPRENTICE", "{\"skills\":\"Java\"")).andExpect(status().isBadRequest());
  }

  @Test
  void anUnknownFileIsNotFound() throws Exception {
    when(service.complete(any(), any(), any(), any())).thenThrow(new NotFoundException("Apprentice not found"));

    mvc.perform(completeProfile("ROLE_APPRENTICE", BODY)).andExpect(status().isNotFound());
  }

  @Test
  void hrCannotEditTheProfile() throws Exception {
    mvc.perform(completeProfile("ROLE_HR", BODY)).andExpect(status().isForbidden());
  }
}
