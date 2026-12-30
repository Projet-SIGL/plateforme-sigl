package com.sigl.apprentis.api;

import com.sigl.apprentis.application.EmployeeNameService;
import com.sigl.apprentis.domain.EmployeeName;
import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.Parameter;
import java.util.List;
import java.util.Set;
import java.util.UUID;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;

@RestController
@RequestMapping("/api/employes")
class EmployeeController {

  record EmployeeNameResponse(UUID userId, String firstName, String lastName) {
    static EmployeeNameResponse of(EmployeeName name) {
      return new EmployeeNameResponse(name.userId(), name.firstName(), name.lastName());
    }
  }

  private final EmployeeNameService service;

  EmployeeController(EmployeeNameService service) {
    this.service = service;
  }

  /** Every internal profile may read names; the school never sees project content (R7). */
  @GetMapping
  @PreAuthorize(
      "hasAnyRole('ADMIN', 'HR', 'MANAGEMENT', 'PROJECT_MANAGER', 'APPRENTICE', 'MASTER',"
          + " 'COLLABORATOR')")
  @Operation(
      summary = "Read the names of employees from their account ids",
      description =
          "Batch lookup for pages that hold Keycloak account ids, such as the project page."
              + " Unknown ids are left out. Sorted by last name, then first name.")
  List<EmployeeNameResponse> names(
      @Parameter(description = "Account ids (JWT sub), comma-separated, 1 to 50")
          @RequestParam
          Set<UUID> userIds) {
    return service.namesOf(userIds).stream().map(EmployeeNameResponse::of).toList();
  }
}
