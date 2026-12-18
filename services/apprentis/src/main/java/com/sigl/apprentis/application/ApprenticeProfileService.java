package com.sigl.apprentis.application;

import com.sigl.apprentis.domain.Apprentice;
import com.sigl.apprentis.domain.ForbiddenActionException;
import com.sigl.apprentis.domain.NotFoundException;
import com.sigl.apprentis.infrastructure.ApprenticeRepository;
import java.util.List;
import java.util.UUID;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

/** The apprentice completes their own profile: skills and technologies (P02, RT-38). */
@Service
public class ApprenticeProfileService {

  private final ApprenticeRepository apprentices;

  public ApprenticeProfileService(ApprenticeRepository apprentices) {
    this.apprentices = apprentices;
  }

  @Transactional(readOnly = true)
  public Apprentice read(UUID apprenticeId, UUID accountId) {
    return ownFile(apprenticeId, accountId);
  }

  @Transactional
  public Apprentice complete(
      UUID apprenticeId, UUID accountId, List<String> skills, List<String> technologies) {
    Apprentice apprentice = ownFile(apprenticeId, accountId);
    apprentice.completeProfile(skills, technologies);
    return apprentices.save(apprentice);
  }

  private Apprentice ownFile(UUID apprenticeId, UUID accountId) {
    Apprentice apprentice =
        apprentices
            .findById(apprenticeId)
            .orElseThrow(() -> new NotFoundException("Apprentice not found"));
    if (!apprentice.belongsTo(accountId)) {
      throw new ForbiddenActionException("An apprentice only edits their own profile");
    }
    return apprentice;
  }
}
