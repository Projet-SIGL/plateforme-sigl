package com.sigl.notifications.infrastructure;

import com.sigl.notifications.application.ApprenticeMasterDirectory;
import com.sigl.notifications.domain.NotFoundException;
import java.util.UUID;
import org.springframework.beans.factory.annotation.Qualifier;
import org.springframework.stereotype.Component;
import org.springframework.web.client.HttpClientErrorException;
import org.springframework.web.client.RestClient;

/** Calls /internal/apprentis/{id}/references of the Apprentis service (see {@link InternalClientConfig}). */
@Component
class RestApprenticeMasterDirectory implements ApprenticeMasterDirectory {

  /** Only the field needed here; the Apprentis service returns more. */
  record ApprenticeReferences(UUID masterId) {}

  private final RestClient apprentices;

  RestApprenticeMasterDirectory(@Qualifier("apprenticesClient") RestClient apprentices) {
    this.apprentices = apprentices;
  }

  @Override
  public UUID masterUserIdOf(UUID apprenticeId) {
    ApprenticeReferences references;
    try {
      references =
          apprentices
              .get()
              .uri("/internal/apprentis/{id}/references", apprenticeId)
              .retrieve()
              .body(ApprenticeReferences.class);
    } catch (HttpClientErrorException.NotFound e) {
      throw new NotFoundException("Apprentice not found: " + apprenticeId);
    }
    if (references == null || references.masterId() == null) {
      throw new NotFoundException("No master for apprentice " + apprenticeId);
    }
    return references.masterId();
  }
}
