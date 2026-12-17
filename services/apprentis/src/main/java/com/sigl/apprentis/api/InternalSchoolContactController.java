package com.sigl.apprentis.api;

import com.sigl.apprentis.application.SchoolContactService;
import com.sigl.apprentis.domain.ContactPosition;
import com.sigl.apprentis.domain.SchoolContact;
import java.util.List;
import java.util.UUID;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.RestController;

/** Service-to-service route, never routed by the gateway; access is checked in SecurityConfig. */
@RestController
class InternalSchoolContactController {

  record ContactReference(UUID contactId, UUID userId, ContactPosition position) {
    static ContactReference of(SchoolContact c) {
      return new ContactReference(c.getId(), c.getUserId(), c.getPosition());
    }
  }

  private final SchoolContactService service;

  InternalSchoolContactController(SchoolContactService service) {
    this.service = service;
  }

  @GetMapping("/internal/ecoles/{schoolId}/contacts")
  List<ContactReference> contacts(@PathVariable UUID schoolId) {
    return service.contactsOf(schoolId).stream().map(ContactReference::of).toList();
  }
}
