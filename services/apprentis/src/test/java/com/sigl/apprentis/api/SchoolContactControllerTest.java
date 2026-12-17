package com.sigl.apprentis.api;

import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.eq;
import static org.mockito.Mockito.verifyNoInteractions;
import static org.mockito.Mockito.when;
import static org.springframework.security.test.web.servlet.request.SecurityMockMvcRequestPostProcessors.jwt;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.put;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.header;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

import com.sigl.apprentis.application.SchoolContactService;
import com.sigl.apprentis.domain.AlreadyExistsException;
import com.sigl.apprentis.domain.InvalidRequestException;
import com.sigl.apprentis.domain.NotFoundException;
import com.sigl.apprentis.domain.ContactPosition;
import com.sigl.apprentis.domain.SchoolContact;
import java.util.UUID;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.autoconfigure.web.servlet.WebMvcTest;
import org.springframework.boot.test.mock.mockito.MockBean;
import org.springframework.context.annotation.Import;
import org.springframework.dao.DataIntegrityViolationException;
import org.springframework.http.MediaType;
import org.springframework.security.core.authority.SimpleGrantedAuthority;
import org.springframework.security.oauth2.jwt.JwtDecoder;
import org.springframework.test.web.servlet.MockMvc;

@WebMvcTest(SchoolContactController.class)
@Import({SecurityConfig.class, ApiExceptionHandler.class})
class SchoolContactControllerTest {

  private static final String BODY = "{\"name\":\"New\",\"email\":\"new@school.fr\",\"phone\":\"0102\"}";

  @Autowired MockMvc mvc;
  @MockBean SchoolContactService service;
  @MockBean JwtDecoder jwtDecoder;

  private final UUID school = UUID.randomUUID();
  private final UUID contact = UUID.randomUUID();

  @Test
  void anApprenticeIsForbidden() throws Exception {
    mvc.perform(
            put("/api/ecoles/{s}/contacts/{c}", school, contact)
                .contentType(MediaType.APPLICATION_JSON)
                .content(BODY)
                .with(jwt().authorities(new SimpleGrantedAuthority("ROLE_APPRENTICE"))))
        .andExpect(status().isForbidden());
  }

  @Test
  void hrUpdatesAContact() throws Exception {
    when(service.update(any(), any(), any(), any(), any(), any()))
        .thenReturn(new SchoolContact(school, UUID.randomUUID(), ContactPosition.REGISTRAR, "New", "new@school.fr", "0102"));

    mvc.perform(
            put("/api/ecoles/{s}/contacts/{c}", school, contact)
                .contentType(MediaType.APPLICATION_JSON)
                .content(BODY)
                .with(jwt().authorities(new SimpleGrantedAuthority("ROLE_HR"))))
        .andExpect(status().isOk())
        .andExpect(jsonPath("$.email").value("new@school.fr"));
  }

  @Test
  void invalidDataIsABadRequest() throws Exception {
    when(service.update(any(), any(), any(), any(), any(), any()))
        .thenThrow(new InvalidRequestException("The contact email is invalid"));

    mvc.perform(
            put("/api/ecoles/{s}/contacts/{c}", school, contact)
                .contentType(MediaType.APPLICATION_JSON)
                .content(BODY)
                .with(jwt().authorities(new SimpleGrantedAuthority("ROLE_HR"))))
        .andExpect(status().isBadRequest());
  }

  private String newContact(UUID account, String position) {
    return "{\"userId\":\"" + account + "\",\"position\":\"" + position
        + "\",\"name\":\"Claire Morel\",\"email\":\"claire.morel@eseo.fr\",\"phone\":\"0241\"}";
  }

  @Test
  void hrRegistersAContact() throws Exception {
    UUID account = UUID.randomUUID();
    SchoolContact created =
        new SchoolContact(school, account, ContactPosition.ACADEMIC_TUTOR, "Claire Morel", "claire.morel@eseo.fr", "0241");
    when(service.create(
            eq(school), eq(account), eq(ContactPosition.ACADEMIC_TUTOR), eq("Claire Morel"), eq("claire.morel@eseo.fr"), eq("0241")))
        .thenReturn(created);

    mvc.perform(
            post("/api/ecoles/{s}/contacts", school)
                .contentType(MediaType.APPLICATION_JSON)
                .content(newContact(account, "ACADEMIC_TUTOR"))
                .with(jwt().authorities(new SimpleGrantedAuthority("ROLE_HR"))))
        .andExpect(status().isCreated())
        .andExpect(header().string("Location", "/api/ecoles/" + school + "/contacts/" + created.getId()))
        .andExpect(jsonPath("$.position").value("ACADEMIC_TUTOR"))
        .andExpect(jsonPath("$.userId").value(account.toString()));
  }

  @Test
  void onlyHrRegistersAContact() throws Exception {
    for (String role : new String[] {"ROLE_SCHOOL", "ROLE_ADMIN", "ROLE_MASTER"}) {
      mvc.perform(
              post("/api/ecoles/{s}/contacts", school)
                  .contentType(MediaType.APPLICATION_JSON)
                  .content(newContact(UUID.randomUUID(), "REGISTRAR"))
                  .with(jwt().authorities(new SimpleGrantedAuthority(role))))
          .andExpect(status().isForbidden());
    }
    verifyNoInteractions(service);
  }

  @Test
  void anInvalidContactIsABadRequest() throws Exception {
    when(service.create(any(), any(), any(), any(), any(), any()))
        .thenThrow(new InvalidRequestException("The contact email is invalid"));

    mvc.perform(
            post("/api/ecoles/{s}/contacts", school)
                .contentType(MediaType.APPLICATION_JSON)
                .content(newContact(UUID.randomUUID(), "REGISTRAR"))
                .with(jwt().authorities(new SimpleGrantedAuthority("ROLE_HR"))))
        .andExpect(status().isBadRequest());
  }

  @Test
  void anUnknownPositionIsABadRequest() throws Exception {
    mvc.perform(
            post("/api/ecoles/{s}/contacts", school)
                .contentType(MediaType.APPLICATION_JSON)
                .content(newContact(UUID.randomUUID(), "DEAN"))
                .with(jwt().authorities(new SimpleGrantedAuthority("ROLE_HR"))))
        .andExpect(status().isBadRequest());
    verifyNoInteractions(service);
  }

  @Test
  void aDuplicateContactIsAConflict() throws Exception {
    when(service.create(any(), any(), any(), any(), any(), any())).thenThrow(new AlreadyExistsException("exists"));

    mvc.perform(
            post("/api/ecoles/{s}/contacts", school)
                .contentType(MediaType.APPLICATION_JSON)
                .content(newContact(UUID.randomUUID(), "REGISTRAR"))
                .with(jwt().authorities(new SimpleGrantedAuthority("ROLE_HR"))))
        .andExpect(status().isConflict());
  }

  @Test
  void aConcurrentRegistrationOfTheSameAccountIsAConflict() throws Exception {
    when(service.create(any(), any(), any(), any(), any(), any()))
        .thenThrow(new DataIntegrityViolationException("school_contact_user_id_key"));

    mvc.perform(
            post("/api/ecoles/{s}/contacts", school)
                .contentType(MediaType.APPLICATION_JSON)
                .content(newContact(UUID.randomUUID(), "REGISTRAR"))
                .with(jwt().authorities(new SimpleGrantedAuthority("ROLE_HR"))))
        .andExpect(status().isConflict());
  }

  @Test
  void aContactOfAnUnknownSchoolIsNotFound() throws Exception {
    when(service.create(any(), any(), any(), any(), any(), any())).thenThrow(new NotFoundException("School not found"));

    mvc.perform(
            post("/api/ecoles/{s}/contacts", school)
                .contentType(MediaType.APPLICATION_JSON)
                .content(newContact(UUID.randomUUID(), "REGISTRAR"))
                .with(jwt().authorities(new SimpleGrantedAuthority("ROLE_HR"))))
        .andExpect(status().isNotFound());
  }

  @Test
  void anAdminCannotEditAContact() throws Exception {
    mvc.perform(
            put("/api/ecoles/{s}/contacts/{c}", school, contact)
                .contentType(MediaType.APPLICATION_JSON)
                .content(BODY)
                .with(jwt().authorities(new SimpleGrantedAuthority("ROLE_ADMIN"))))
        .andExpect(status().isForbidden());
  }
}
