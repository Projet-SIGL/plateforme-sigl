package com.sigl.apprentis.api;

import static org.mockito.Mockito.when;
import static org.springframework.security.test.web.servlet.request.SecurityMockMvcRequestPostProcessors.jwt;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

import com.sigl.apprentis.application.SchoolContactService;
import com.sigl.apprentis.domain.ContactPosition;
import com.sigl.apprentis.domain.NotFoundException;
import com.sigl.apprentis.domain.SchoolContact;
import java.util.List;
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

/** RT-25 for /internal/ecoles/{id}/contacts: service account only. */
@WebMvcTest(InternalSchoolContactController.class)
@Import({SecurityConfig.class, ApiExceptionHandler.class})
class InternalSchoolContactControllerTest {

  private static final String URL = "/internal/ecoles/{id}/contacts";

  @Autowired MockMvc mvc;
  @MockBean SchoolContactService service;
  @MockBean JwtDecoder jwtDecoder;

  private final UUID school = UUID.randomUUID();

  @Test
  void aServiceAccountReadsTheContacts() throws Exception {
    UUID account = UUID.randomUUID();
    SchoolContact tutor =
        new SchoolContact(school, account, ContactPosition.ACADEMIC_TUTOR, "Tutor", "t@school.fr", null);
    when(service.contactsOf(school)).thenReturn(List.of(tutor));

    mvc.perform(get(URL, school).with(serviceAccount()))
        .andExpect(status().isOk())
        .andExpect(jsonPath("$[0].contactId").value(tutor.getId().toString()))
        .andExpect(jsonPath("$[0].userId").value(account.toString()))
        .andExpect(jsonPath("$[0].position").value("ACADEMIC_TUTOR"));
  }

  @Test
  void aSchoolWithoutContactsGivesAnEmptyArray() throws Exception {
    when(service.contactsOf(school)).thenReturn(List.of());

    mvc.perform(get(URL, school).with(serviceAccount()))
        .andExpect(status().isOk())
        .andExpect(jsonPath("$").isEmpty());
  }

  @Test
  void anUnknownSchoolIsNotFound() throws Exception {
    when(service.contactsOf(school)).thenThrow(new NotFoundException("School not found"));

    mvc.perform(get(URL, school).with(serviceAccount())).andExpect(status().isNotFound());
  }

  @ParameterizedTest
  @ValueSource(strings = {"ADMIN", "HR", "SCHOOL", "APPRENTICE"})
  void aUserTokenIsForbidden(String role) throws Exception {
    mvc.perform(get(URL, school).with(jwt().authorities(new SimpleGrantedAuthority("ROLE_" + role))))
        .andExpect(status().isForbidden());
  }

  @Test
  void noTokenIsUnauthorized() throws Exception {
    mvc.perform(get(URL, school)).andExpect(status().isUnauthorized());
  }

  private static org.springframework.test.web.servlet.request.RequestPostProcessor serviceAccount() {
    return jwt().authorities(new SimpleGrantedAuthority("ROLE_INTERNAL_SERVICE"));
  }
}
