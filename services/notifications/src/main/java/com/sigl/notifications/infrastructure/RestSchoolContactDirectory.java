package com.sigl.notifications.infrastructure;

import com.sigl.notifications.application.SchoolContactDirectory;
import com.sigl.notifications.domain.NotFoundException;
import java.util.List;
import java.util.UUID;
import org.springframework.beans.factory.annotation.Qualifier;
import org.springframework.core.ParameterizedTypeReference;
import org.springframework.stereotype.Component;
import org.springframework.web.client.HttpClientErrorException;
import org.springframework.web.client.RestClient;

/** Calls /internal/ecoles/{id}/contacts of the Apprentis service (see {@link InternalClientConfig}). */
@Component
class RestSchoolContactDirectory implements SchoolContactDirectory {

  /** Only the field needed here; the Apprentis service may return more. */
  record SchoolContactReference(UUID userId) {}

  private final RestClient apprentices;

  RestSchoolContactDirectory(@Qualifier("apprenticesClient") RestClient apprentices) {
    this.apprentices = apprentices;
  }

  @Override
  public List<UUID> contactUserIdsOf(UUID schoolId) {
    try {
      List<SchoolContactReference> contacts =
          apprentices
              .get()
              .uri("/internal/ecoles/{id}/contacts", schoolId)
              .retrieve()
              .body(new ParameterizedTypeReference<>() {});
      return contacts == null ? List.of() : contacts.stream().map(SchoolContactReference::userId).toList();
    } catch (HttpClientErrorException.NotFound e) {
      throw new NotFoundException("School not found: " + schoolId);
    }
  }
}
