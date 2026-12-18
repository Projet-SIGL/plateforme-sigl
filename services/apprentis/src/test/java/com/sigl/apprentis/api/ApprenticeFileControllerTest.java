package com.sigl.apprentis.api;

import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.eq;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;
import static org.springframework.security.test.web.servlet.request.SecurityMockMvcRequestPostProcessors.jwt;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

import com.sigl.apprentis.application.ApprenticeFileService;
import com.sigl.apprentis.application.ApprenticeFileService.FileReader;
import com.sigl.apprentis.domain.Apprentice;
import com.sigl.apprentis.domain.ForbiddenActionException;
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

@WebMvcTest(ApprenticeFileController.class)
@Import({SecurityConfig.class, ApiExceptionHandler.class})
class ApprenticeFileControllerTest {

  @Autowired MockMvc mvc;
  @MockBean ApprenticeFileService service;
  @MockBean JwtDecoder jwtDecoder;

  private final UUID master = UUID.randomUUID();
  private final Apprentice ap01 = new Apprentice("AP01", UUID.randomUUID(), master, UUID.randomUUID());

  private MockHttpServletRequestBuilder readFile(UUID account, String role) {
    return get("/api/apprentis/{id}", ap01.getId())
        .with(jwt().jwt(j -> j.subject(account.toString())).authorities(new SimpleGrantedAuthority(role)));
  }

  @Test
  void theMasterReadsTheFileOfTheirApprentice() throws Exception {
    ap01.completeProfile(List.of("Java"), List.of("React"));
    when(service.read(new FileReader(master, false), ap01.getId())).thenReturn(ap01);

    mvc.perform(readFile(master, "ROLE_MASTER"))
        .andExpect(status().isOk())
        .andExpect(jsonPath("$.name").value("AP01"))
        .andExpect(jsonPath("$.masterId").value(master.toString()))
        .andExpect(jsonPath("$.skills[0]").value("Java"))
        .andExpect(jsonPath("$.archived").value(false));
  }

  @Test
  void theMasterIsRefusedAnotherFile() throws Exception {
    when(service.read(any(), any())).thenThrow(new ForbiddenActionException("not supervised"));

    mvc.perform(readFile(master, "ROLE_MASTER")).andExpect(status().isForbidden());
  }

  @Test
  void hrIsMarkedAsSuch() throws Exception {
    UUID hr = UUID.randomUUID();
    when(service.read(any(), any())).thenReturn(ap01);

    mvc.perform(readFile(hr, "ROLE_HR")).andExpect(status().isOk());

    verify(service).read(eq(new FileReader(hr, true)), eq(ap01.getId()));
  }

  @Test
  void aSchoolContactCannotReadAFile() throws Exception {
    mvc.perform(readFile(UUID.randomUUID(), "ROLE_SCHOOL")).andExpect(status().isForbidden());
  }

  @Test
  void aProjectManagerCannotReadAFile() throws Exception {
    mvc.perform(readFile(UUID.randomUUID(), "ROLE_PROJECT_MANAGER")).andExpect(status().isForbidden());
  }
}
