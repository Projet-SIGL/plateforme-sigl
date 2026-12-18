package com.sigl.apprentis.application;

import com.sigl.apprentis.domain.Apprentice;
import com.sigl.apprentis.domain.ForbiddenActionException;
import com.sigl.apprentis.domain.NotFoundException;
import com.sigl.apprentis.infrastructure.ApprenticeRepository;
import java.util.UUID;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

/** Reads one apprentice file: HR any file, the master their apprentices (M01), the apprentice their own. */
@Service
public class ApprenticeFileService {

  /** The caller's account and whether they hold the HR role. */
  public record FileReader(UUID accountId, boolean hr) {}

  private final ApprenticeRepository apprentices;

  public ApprenticeFileService(ApprenticeRepository apprentices) {
    this.apprentices = apprentices;
  }

  @Transactional(readOnly = true)
  public Apprentice read(FileReader reader, UUID apprenticeId) {
    if (reader.hr()) {
      return apprentices
          .findById(apprenticeId)
          .orElseThrow(() -> new NotFoundException("Apprentice not found"));
    }
    // Same 403 whether the file exists or not, so that the ids of other files are not disclosed.
    return apprentices
        .findById(apprenticeId)
        .filter(a -> a.isSupervisedBy(reader.accountId()) || a.belongsTo(reader.accountId()))
        .orElseThrow(
            () -> new ForbiddenActionException("Only HR, the master and the apprentice read this file"));
  }
}
