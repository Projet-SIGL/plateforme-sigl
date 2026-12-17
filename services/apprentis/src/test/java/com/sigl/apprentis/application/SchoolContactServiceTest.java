package com.sigl.apprentis.application;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.never;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

import com.sigl.apprentis.application.ApprenticeService.Viewer;
import com.sigl.apprentis.domain.AlreadyExistsException;
import com.sigl.apprentis.domain.ForbiddenActionException;
import com.sigl.apprentis.domain.InvalidRequestException;
import com.sigl.apprentis.domain.NotFoundException;
import com.sigl.apprentis.domain.ContactPosition;
import com.sigl.apprentis.domain.SchoolContact;
import com.sigl.apprentis.infrastructure.SchoolContactRepository;
import java.util.List;
import java.util.Optional;
import java.util.UUID;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;

@ExtendWith(MockitoExtension.class)
class SchoolContactServiceTest {

  @Mock SchoolContactRepository contacts;

  private final UUID school = UUID.randomUUID();
  private SchoolContact contact;
  private SchoolContactService service;

  @BeforeEach
  void setUp() {
    contact = new SchoolContact(school, UUID.randomUUID(), ContactPosition.REGISTRAR, "Old", "old@school.fr", null);
    service = new SchoolContactService(contacts);
  }

  @Test
  void hrUpdatesAnyContact() {
    when(contacts.findById(contact.getId())).thenReturn(Optional.of(contact));
    when(contacts.save(any())).thenAnswer(i -> i.getArgument(0));

    SchoolContact result =
        service.update(new Viewer(false, null), school, contact.getId(), "New", "new@school.fr", "0102");

    assertThat(result.getName()).isEqualTo("New");
    assertThat(result.getPhone()).isEqualTo("0102");
  }

  @Test
  void aContactOfAnotherSchoolIsRefused() {
    UUID other = UUID.randomUUID();
    SchoolContact foreign = new SchoolContact(other, UUID.randomUUID(), ContactPosition.REGISTRAR, "X", "x@other.fr", null);
    when(contacts.findById(foreign.getId())).thenReturn(Optional.of(foreign));

    assertThatThrownBy(
            () -> service.update(new Viewer(true, school), other, foreign.getId(), "X", "x@other.fr", null))
        .isInstanceOf(ForbiddenActionException.class);
  }

  @Test
  void unknownContactIsNotFound() {
    UUID id = UUID.randomUUID();
    when(contacts.findById(id)).thenReturn(Optional.empty());

    assertThatThrownBy(() -> service.update(new Viewer(false, null), school, id, "A", "a@b.fr", null))
        .isInstanceOf(NotFoundException.class);
  }

  @Test
  void invalidEmailIsRejected() {
    when(contacts.findById(contact.getId())).thenReturn(Optional.of(contact));

    assertThatThrownBy(
            () -> service.update(new Viewer(false, null), school, contact.getId(), "A", "not-an-email", null))
        .isInstanceOf(InvalidRequestException.class);
  }

  @Test
  void listsTheContactsOfAKnownSchool() {
    when(contacts.schoolExists(school)).thenReturn(true);
    when(contacts.findBySchoolIdOrderByNameAsc(school)).thenReturn(List.of(contact));

    assertThat(service.contactsOf(school)).containsExactly(contact);
  }

  @Test
  void anUnknownSchoolIsNotFound() {
    UUID unknown = UUID.randomUUID();
    when(contacts.schoolExists(unknown)).thenReturn(false);

    assertThatThrownBy(() -> service.contactsOf(unknown)).isInstanceOf(NotFoundException.class);
  }

  @Test
  void aContactNeedsAnAccountAndAPosition() {
    assertThatThrownBy(
            () -> new SchoolContact(school, null, ContactPosition.REGISTRAR, "A", "a@school.fr", null))
        .isInstanceOf(InvalidRequestException.class);
    assertThatThrownBy(() -> new SchoolContact(school, UUID.randomUUID(), null, "A", "a@school.fr", null))
        .isInstanceOf(InvalidRequestException.class);
  }

  @Test
  void hrRegistersTheThreeContactsOfASchool() {
    when(contacts.schoolExists(school)).thenReturn(true);
    when(contacts.save(any())).thenAnswer(call -> call.getArgument(0));

    for (ContactPosition position : ContactPosition.values()) {
      SchoolContact created =
          service.create(school, UUID.randomUUID(), position, "Contact " + position, position + "@school.fr", null);
      assertThat(created.getSchoolId()).isEqualTo(school);
      assertThat(created.getPosition()).isEqualTo(position);
    }
  }

  @Test
  void aContactOfAnUnknownSchoolIsNotFound() {
    when(contacts.schoolExists(school)).thenReturn(false);

    assertThatThrownBy(
            () -> service.create(school, UUID.randomUUID(), ContactPosition.REGISTRAR, "A", "a@school.fr", null))
        .isInstanceOf(NotFoundException.class);
  }

  @Test
  void aContactWithoutNameIsRejected() {
    when(contacts.schoolExists(school)).thenReturn(true);

    assertThatThrownBy(
            () -> service.create(school, UUID.randomUUID(), ContactPosition.REGISTRAR, " ", "a@school.fr", null))
        .isInstanceOf(InvalidRequestException.class);
    verify(contacts, never()).save(any());
  }

  @Test
  void aContactWithAnInvalidEmailIsRejected() {
    when(contacts.schoolExists(school)).thenReturn(true);

    assertThatThrownBy(
            () -> service.create(school, UUID.randomUUID(), ContactPosition.REGISTRAR, "A", "not-an-email", null))
        .isInstanceOf(InvalidRequestException.class);
    verify(contacts, never()).save(any());
  }

  @Test
  void aContactWithoutPositionIsRejected() {
    when(contacts.schoolExists(school)).thenReturn(true);

    assertThatThrownBy(() -> service.create(school, UUID.randomUUID(), null, "A", "a@school.fr", null))
        .isInstanceOf(InvalidRequestException.class);
  }

  @Test
  void anAccountAlreadyUsedByAContactIsAConflict() {
    UUID account = UUID.randomUUID();
    when(contacts.schoolExists(school)).thenReturn(true);
    when(contacts.existsByUserId(account)).thenReturn(true);

    assertThatThrownBy(() -> service.create(school, account, ContactPosition.REGISTRAR, "A", "a@school.fr", null))
        .isInstanceOf(AlreadyExistsException.class);
    verify(contacts, never()).save(any());
  }

  @Test
  void anEmailAlreadyUsedByAContactIsAConflict() {
    when(contacts.schoolExists(school)).thenReturn(true);
    when(contacts.existsByEmailIgnoreCase("a@school.fr")).thenReturn(true);

    assertThatThrownBy(
            () -> service.create(school, UUID.randomUUID(), ContactPosition.REGISTRAR, "A", "a@school.fr", null))
        .isInstanceOf(AlreadyExistsException.class);
    verify(contacts, never()).save(any());
  }
}
