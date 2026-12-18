package com.sigl.apprentis.application;

import com.sigl.apprentis.domain.AlreadyExistsException;
import com.sigl.apprentis.domain.Apprentice;
import com.sigl.apprentis.domain.InvalidRequestException;
import com.sigl.apprentis.infrastructure.ApprenticeRepository;
import com.sigl.apprentis.infrastructure.SchoolRepository;
import java.time.LocalDate;
import java.util.UUID;
import org.springframework.dao.DataIntegrityViolationException;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

/**
 * Story R01: HR registers a new apprentice and links the file to the apprentice's Keycloak
 * account. The account itself is created by an admin (A01): this service only reads Keycloak
 * (PPO decision on #44, no manage-users right), so it checks that the account holds the
 * APPRENTICE role before saving anything.
 */
@Service
public class ApprenticeRegistrationService {

  static final String APPRENTICE_ROLE = "APPRENTICE";

  /** What HR types in the registration form, and the account chosen for the apprentice. */
  public record Registration(
      UUID userId,
      String firstName,
      String lastName,
      String email,
      LocalDate contractStartDate,
      LocalDate contractEndDate,
      String hostDepartment,
      UUID schoolId,
      UUID masterId) {}

  private final ApprenticeRepository apprentices;
  private final SchoolRepository schools;
  private final EmployeeDirectory directory;

  public ApprenticeRegistrationService(
      ApprenticeRepository apprentices, SchoolRepository schools, EmployeeDirectory directory) {
    this.apprentices = apprentices;
    this.schools = schools;
    this.directory = directory;
  }

  @Transactional
  public Apprentice register(Registration form) {
    String firstName = required(form.firstName(), "first name");
    String lastName = required(form.lastName(), "last name");
    String email = required(form.email(), "e-mail address");
    String hostDepartment = required(form.hostDepartment(), "host department");
    if (!email.matches("[^@\\s]+@[^@\\s]+\\.[^@\\s]+")) {
      throw new InvalidRequestException("The e-mail address is invalid");
    }
    if (form.userId() == null) {
      throw new InvalidRequestException("The apprentice's account is required");
    }
    Apprentice.checkContract(form.contractStartDate(), form.contractEndDate());
    if (form.schoolId() == null || !schools.existsById(form.schoolId())) {
      throw new InvalidRequestException("The school is unknown: register or select it first");
    }
    if (form.masterId() == null) {
      throw new InvalidRequestException("The apprenticeship master is required");
    }
    if (apprentices.existsByEmailIgnoreCase(email)) {
      throw new AlreadyExistsException("An apprentice already uses this e-mail address");
    }
    if (apprentices.existsByUserId(form.userId())) {
      throw new AlreadyExistsException("This account already has an apprentice file");
    }
    // Keycloak last: a 503 here leaves nothing saved, and HR can retry.
    requireApprenticeAccount(form.userId());
    ApprenticeService.requireMaster(directory, form.masterId());
    try {
      return apprentices.saveAndFlush(
          Apprentice.register(
              firstName + " " + lastName,
              email,
              form.contractStartDate(),
              form.contractEndDate(),
              hostDepartment,
              form.schoolId(),
              form.masterId(),
              form.userId()));
    } catch (DataIntegrityViolationException e) {
      // A concurrent registration won the e-mail or the account (unique indexes of V7 and V4).
      throw new AlreadyExistsException("An apprentice already uses this e-mail address or account");
    }
  }

  private void requireApprenticeAccount(UUID userId) {
    boolean apprentice =
        directory.realmRolesOf(userId).map(roles -> roles.contains(APPRENTICE_ROLE)).orElse(false);
    if (!apprentice) {
      throw new InvalidRequestException("The account must exist and hold the APPRENTICE role");
    }
  }

  private static String required(String value, String field) {
    if (value == null || value.isBlank()) {
      throw new InvalidRequestException("The " + field + " is required");
    }
    return value.strip();
  }
}
