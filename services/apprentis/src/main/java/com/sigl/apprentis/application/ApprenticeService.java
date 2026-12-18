package com.sigl.apprentis.application;

import com.sigl.apprentis.domain.Apprentice;
import com.sigl.apprentis.domain.ForbiddenActionException;
import com.sigl.apprentis.domain.InvalidRequestException;
import com.sigl.apprentis.domain.NotFoundException;
import com.sigl.apprentis.infrastructure.ApprenticeRepository;
import java.util.List;
import java.util.UUID;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

@Service
public class ApprenticeService {

  /** The caller: whether they are a school contact, and the school they belong to. */
  public record Viewer(boolean school, UUID schoolId) {}

  /** Realm role an account needs to be designated as apprenticeship master. */
  static final String MASTER_ROLE = "MASTER";

  private final ApprenticeRepository apprentices;
  private final EmployeeDirectory directory;

  public ApprenticeService(ApprenticeRepository apprentices, EmployeeDirectory directory) {
    this.apprentices = apprentices;
    this.directory = directory;
  }

  /** A school contact only sees the apprentices of their own school (rule R07). */
  @Transactional(readOnly = true)
  public List<Apprentice> search(Viewer viewer, String text) {
    String query = text == null ? "" : text.trim();
    if (viewer.school()) {
      if (viewer.schoolId() == null) {
        throw new ForbiddenActionException("The school of this contact is unknown");
      }
      return apprentices.findByArchivedFalseAndSchoolIdAndNameContainingIgnoreCase(
          viewer.schoolId(), query);
    }
    return apprentices.findByArchivedFalseAndNameContainingIgnoreCase(query);
  }

  /**
   * Story R04: HR designates the apprenticeship master among the employees of the company. Until
   * the Employee table of the data dictionary exists, an employee who may be a master is a
   * Keycloak account holding the MASTER role; a school contact (SCHOOL only) is refused.
   */
  @Transactional
  public Apprentice assignMaster(UUID apprenticeId, UUID masterUserId) {
    if (masterUserId == null) {
      throw new InvalidRequestException("The master account is required");
    }
    Apprentice apprentice =
        apprentices
            .findById(apprenticeId)
            .orElseThrow(() -> new NotFoundException("Apprentice not found"));
    // Before the Keycloak call: an archived file is refused even when Keycloak does not answer.
    apprentice.checkMasterCanChange();
    requireMaster(directory, masterUserId);
    apprentice.assignMaster(masterUserId);
    return apprentices.save(apprentice);
  }

  /** An employee who may be a master holds the MASTER role; a school contact never does. */
  static void requireMaster(EmployeeDirectory directory, UUID userId) {
    boolean isMaster =
        directory.realmRolesOf(userId).map(roles -> roles.contains(MASTER_ROLE)).orElse(false);
    if (!isMaster) {
      throw new InvalidRequestException("The master must be an employee holding the MASTER role");
    }
  }
}
