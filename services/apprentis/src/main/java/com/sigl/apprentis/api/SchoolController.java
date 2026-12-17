package com.sigl.apprentis.api;

import com.sigl.apprentis.application.SchoolService;
import com.sigl.apprentis.domain.School;
import com.sigl.apprentis.domain.SchoolAlreadyExistsException;
import jakarta.validation.Valid;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.Size;
import java.net.URI;
import java.util.List;
import java.util.UUID;
import org.springframework.http.HttpStatus;
import org.springframework.http.ProblemDetail;
import org.springframework.http.ResponseEntity;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.web.bind.annotation.ExceptionHandler;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;

/** Schools (story R02): HR registers a new school or selects an existing one. */
@RestController
@RequestMapping("/api/ecoles")
class SchoolController {

  record CreateSchoolRequest(
      @NotBlank @Size(max = 200) String name, @NotBlank @Size(max = 255) String address) {}

  record SchoolResponse(UUID id, String name, String address) {
    static SchoolResponse of(School school) {
      return new SchoolResponse(school.getId(), school.getName(), school.getAddress());
    }
  }

  private final SchoolService service;

  SchoolController(SchoolService service) {
    this.service = service;
  }

  @PostMapping
  @PreAuthorize("hasRole('HR')")
  ResponseEntity<SchoolResponse> create(@Valid @RequestBody CreateSchoolRequest request) {
    School school = service.create(request.name(), request.address());
    return ResponseEntity.created(URI.create("/api/ecoles/" + school.getId()))
        .body(SchoolResponse.of(school));
  }

  /** Lets HR pick an existing school when registering an apprentice. */
  @GetMapping
  @PreAuthorize("hasAnyRole('HR', 'ADMIN')")
  List<SchoolResponse> search(@RequestParam(required = false) String recherche) {
    return service.search(recherche).stream().map(SchoolResponse::of).toList();
  }

  /** The 409 names the existing school, so that the client offers to select it instead. */
  @ExceptionHandler(SchoolAlreadyExistsException.class)
  ProblemDetail alreadyExists(SchoolAlreadyExistsException e) {
    ProblemDetail problem = ProblemDetail.forStatusAndDetail(HttpStatus.CONFLICT, e.getMessage());
    problem.setProperty("existingSchool", SchoolResponse.of(e.getExisting()));
    return problem;
  }
}
