package com.sigl.apprentis.api;

import com.sigl.apprentis.application.CalendarService;
import com.sigl.apprentis.domain.CalendarPeriod;
import com.sigl.apprentis.domain.PeriodType;
import java.time.LocalDate;
import java.util.UUID;
import org.springframework.http.HttpStatus;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.PutMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.ResponseStatus;
import org.springframework.web.bind.annotation.RestController;

@RestController
@RequestMapping("/api/apprentis/{apprenticeId}/examens")
class ExamController {

  record ExamRequest(LocalDate start, LocalDate end) {}

  record ExamResponse(UUID id, PeriodType type, LocalDate start, LocalDate end) {
    static ExamResponse of(CalendarPeriod p) {
      return new ExamResponse(p.getId(), p.getType(), p.getStartDate(), p.getEndDate());
    }
  }

  private final CalendarService service;

  ExamController(CalendarService service) {
    this.service = service;
  }

  @PostMapping
  @ResponseStatus(HttpStatus.CREATED)
  @PreAuthorize("hasAnyRole('HR', 'ADMIN')")
  ExamResponse add(@PathVariable UUID apprenticeId, @RequestBody ExamRequest body) {
    return ExamResponse.of(service.addExam(apprenticeId, body.start(), body.end()));
  }

  @PutMapping("/{periodId}")
  @PreAuthorize("hasAnyRole('HR', 'ADMIN')")
  ExamResponse update(
      @PathVariable UUID apprenticeId, @PathVariable UUID periodId, @RequestBody ExamRequest body) {
    return ExamResponse.of(service.updateExam(apprenticeId, periodId, body.start(), body.end()));
  }
}
