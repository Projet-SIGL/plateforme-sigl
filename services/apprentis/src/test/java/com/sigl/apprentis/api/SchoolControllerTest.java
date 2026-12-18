package com.sigl.apprentis.api;

import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.eq;
import static org.mockito.Mockito.verifyNoInteractions;
import static org.mockito.Mockito.when;
import static org.springframework.security.test.web.servlet.request.SecurityMockMvcRequestPostProcessors.jwt;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.header;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

import com.sigl.apprentis.application.SchoolService;
import com.sigl.apprentis.domain.SchoolAlreadyExistsException;
import com.sigl.apprentis.domain.School;
import java.util.List;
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

@WebMvcTest(SchoolController.class)
@Import({SecurityConfig.class, ApiExceptionHandler.class})
class SchoolControllerTest {

  private static final String ESEO = "{\"name\":\"ESEO\",\"address\":\"10 bd Jean Jeanneteau, Angers\"}";

  @Autowired MockMvc mvc;
  @MockBean SchoolService service;
  @MockBean JwtDecoder jwtDecoder;

  private static MockHttpServletRequestBuilder createSchool(String body) {
    return post("/api/ecoles").contentType(MediaType.APPLICATION_JSON).content(body);
  }

  @Test
  void requiresAToken() throws Exception {
    mvc.perform(createSchool(ESEO)).andExpect(status().isUnauthorized());
  }

  @Test
  void hrCreatesASchool() throws Exception {
    School eseo = new School("ESEO", "10 bd Jean Jeanneteau, Angers");
    when(service.create("ESEO", "10 bd Jean Jeanneteau, Angers")).thenReturn(eseo);

    mvc.perform(createSchool(ESEO).with(jwt().authorities(new SimpleGrantedAuthority("ROLE_HR"))))
        .andExpect(status().isCreated())
        .andExpect(header().string("Location", "/api/ecoles/" + eseo.getId()))
        .andExpect(jsonPath("$.id").value(eseo.getId().toString()))
        .andExpect(jsonPath("$.name").value("ESEO"))
        .andExpect(jsonPath("$.address").value("10 bd Jean Jeanneteau, Angers"));
  }

  @Test
  void aSchoolWithTheSameNameIsAConflict() throws Exception {
    School existing = new School("ESEO", "10 bd Jean Jeanneteau, Angers");
    when(service.create(any(), any())).thenThrow(new SchoolAlreadyExistsException(existing));

    mvc.perform(createSchool(ESEO).with(jwt().authorities(new SimpleGrantedAuthority("ROLE_HR"))))
        .andExpect(status().isConflict())
        .andExpect(jsonPath("$.existingSchool.id").value(existing.getId().toString()))
        .andExpect(jsonPath("$.existingSchool.name").value("ESEO"));
  }

  @Test
  void onlyHrCreatesASchool() throws Exception {
    mvc.perform(createSchool(ESEO).with(jwt().authorities(new SimpleGrantedAuthority("ROLE_SCHOOL"))))
        .andExpect(status().isForbidden());
    verifyNoInteractions(service);
  }

  @Test
  void refusesAMissingAddress() throws Exception {
    mvc.perform(
            createSchool("{\"name\":\"ESEO\"}").with(jwt().authorities(new SimpleGrantedAuthority("ROLE_HR"))))
        .andExpect(status().isBadRequest());
    verifyNoInteractions(service);
  }

  @Test
  void refusesANameLongerThanTheDataDictionary() throws Exception {
    String body = "{\"name\":\"" + "x".repeat(201) + "\",\"address\":\"Angers\"}";
    mvc.perform(createSchool(body).with(jwt().authorities(new SimpleGrantedAuthority("ROLE_HR"))))
        .andExpect(status().isBadRequest());
  }

  @Test
  void hrSearchesTheSchoolsToSelectOne() throws Exception {
    when(service.search(eq("es"))).thenReturn(List.of(new School("ESEO", "Angers")));

    mvc.perform(
            get("/api/ecoles")
                .param("recherche", "es")
                .with(jwt().authorities(new SimpleGrantedAuthority("ROLE_HR"))))
        .andExpect(status().isOk())
        .andExpect(jsonPath("$[0].name").value("ESEO"));
  }

  @Test
  void anApprenticeCannotListTheSchools() throws Exception {
    mvc.perform(get("/api/ecoles").with(jwt().authorities(new SimpleGrantedAuthority("ROLE_APPRENTICE"))))
        .andExpect(status().isForbidden());
  }

  @Test
  void anAdminCannotListTheSchools() throws Exception {
    mvc.perform(get("/api/ecoles").with(jwt().authorities(new SimpleGrantedAuthority("ROLE_ADMIN"))))
        .andExpect(status().isForbidden());
  }
}
