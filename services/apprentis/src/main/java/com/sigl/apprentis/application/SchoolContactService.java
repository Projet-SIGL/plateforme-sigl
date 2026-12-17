package com.sigl.apprentis.application;

import com.sigl.apprentis.application.ApprenticeService.Viewer;
import com.sigl.apprentis.domain.AlreadyExistsException;
import com.sigl.apprentis.domain.ContactPosition;
import com.sigl.apprentis.domain.ForbiddenActionException;
import com.sigl.apprentis.domain.NotFoundException;
import com.sigl.apprentis.domain.SchoolContact;
import com.sigl.apprentis.infrastructure.SchoolContactRepository;
import java.util.List;
import java.util.UUID;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

@Service
public class SchoolContactService {

  private final SchoolContactRepository contacts;

  public SchoolContactService(SchoolContactRepository contacts) {
    this.contacts = contacts;
  }

  /**
   * HR registers a contact of a school (R03). The contact signs in with an existing Keycloak
   * account (created by an admin, A01), referenced by its id; one account and one e-mail address
   * belong to a single contact (data dictionary).
   */
  @Transactional
  public SchoolContact create(
      UUID schoolId,
      UUID userId,
      ContactPosition position,
      String name,
      String email,
      String phone) {
    if (!contacts.schoolExists(schoolId)) {
      throw new NotFoundException("School not found");
    }
    SchoolContact contact = new SchoolContact(schoolId, userId, position, name, email, phone);
    if (contacts.existsByUserId(userId)) {
      throw new AlreadyExistsException("This account is already a school contact");
    }
    if (contacts.existsByEmailIgnoreCase(contact.getEmail())) {
      throw new AlreadyExistsException("A school contact already uses this e-mail address");
    }
    return contacts.save(contact);
  }

  /** HR and admins edit any contact; a school contact only edits contacts of its own school. */
  @Transactional
  public SchoolContact update(
      Viewer viewer, UUID schoolId, UUID contactId, String name, String email, String phone) {
    SchoolContact contact =
        contacts
            .findById(contactId)
            .filter(c -> c.getSchoolId().equals(schoolId))
            .orElseThrow(() -> new NotFoundException("Contact not found"));
    if (viewer.school() && !schoolId.equals(viewer.schoolId())) {
      throw new ForbiddenActionException("A school contact can only edit its own school");
    }
    contact.update(name, email, phone);
    return contacts.save(contact);
  }

  /** Contacts of a school, for internal callers (Notifications, E04). */
  @Transactional(readOnly = true)
  public List<SchoolContact> contactsOf(UUID schoolId) {
    if (!contacts.schoolExists(schoolId)) {
      throw new NotFoundException("School not found");
    }
    return contacts.findBySchoolIdOrderByNameAsc(schoolId);
  }
}
