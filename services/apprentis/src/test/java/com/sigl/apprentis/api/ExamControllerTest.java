package com.sigl.apprentis.api;

import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.when;
import static org.springframework.security.test.web.servlet.request.SecurityMockMvcRequestPostProcessors.jwt;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.put;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

import com.sigl.apprentis.application.CalendarService;
import com.sigl.apprentis.domain.CalendarPeriod;
import com.sigl.apprentis.domain.PeriodType;
import java.time.LocalDate;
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

@WebMvcTest(CalendarController.class)
@Import({SecurityConfig.class, ApiExceptionHandler.class})
class ExamControllerTest {

  private static final String BODY = "{\"type\":\"EXAM\",\"start\":\"2026-09-15\",\"end\":\"2026-09-16\"}";

  @Autowired MockMvc mvc;
  @MockBean CalendarService service;
  @MockBean JwtDecoder jwtDecoder;

  private final UUID apprentice = UUID.randomUUID();

  @Test
  void hrEntersAnExam() throws Exception {
    when(service.addExam(any(), any(), any()))
        .thenReturn(new CalendarPeriod(apprentice, PeriodType.EXAM, LocalDate.of(2026, 9, 15), LocalDate.of(2026, 9, 16)));

    mvc.perform(
            post("/api/apprentis/{id}/calendrier/evenements", apprentice)
                .contentType(MediaType.APPLICATION_JSON)
                .content(BODY)
                .with(jwt().authorities(new SimpleGrantedAuthority("ROLE_HR"))))
        .andExpect(status().isCreated())
        .andExpect(jsonPath("$.type").value("EXAM"));
  }

  @Test
  void hrUpdatesAnExam() throws Exception {
    when(service.updateExam(any(), any(), any(), any()))
        .thenReturn(new CalendarPeriod(apprentice, PeriodType.EXAM, LocalDate.of(2026, 9, 20), LocalDate.of(2026, 9, 22)));

    mvc.perform(
            put("/api/apprentis/{id}/calendrier/evenements/{p}", apprentice, UUID.randomUUID())
                .contentType(MediaType.APPLICATION_JSON)
                .content(BODY)
                .with(jwt().authorities(new SimpleGrantedAuthority("ROLE_HR"))))
        .andExpect(status().isOk());
  }

  @Test
  void anApprenticeCannotEnterExams() throws Exception {
    mvc.perform(
            post("/api/apprentis/{id}/calendrier/evenements", apprentice)
                .contentType(MediaType.APPLICATION_JSON)
                .content(BODY)
                .with(jwt().authorities(new SimpleGrantedAuthority("ROLE_APPRENTICE"))))
        .andExpect(status().isForbidden());
  }

  @Test
  void anAdminCannotEnterNorUpdateExams() throws Exception {
    mvc.perform(
            post("/api/apprentis/{id}/calendrier/evenements", apprentice)
                .contentType(MediaType.APPLICATION_JSON)
                .content(BODY)
                .with(jwt().authorities(new SimpleGrantedAuthority("ROLE_ADMIN"))))
        .andExpect(status().isForbidden());
    mvc.perform(
            put("/api/apprentis/{id}/calendrier/evenements/{p}", apprentice, UUID.randomUUID())
                .contentType(MediaType.APPLICATION_JSON)
                .content(BODY)
                .with(jwt().authorities(new SimpleGrantedAuthority("ROLE_ADMIN"))))
        .andExpect(status().isForbidden());
  }
}
