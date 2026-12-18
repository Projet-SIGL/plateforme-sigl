package com.sigl.apprentis.application;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.never;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.verifyNoInteractions;
import static org.mockito.Mockito.when;

import com.sigl.apprentis.application.ApprenticeRegistrationService.Registration;
import com.sigl.apprentis.domain.AlreadyExistsException;
import com.sigl.apprentis.domain.Apprentice;
import com.sigl.apprentis.domain.InvalidRequestException;
import com.sigl.apprentis.domain.ServiceUnavailableException;
import com.sigl.apprentis.infrastructure.ApprenticeRepository;
import com.sigl.apprentis.infrastructure.SchoolRepository;
import java.time.LocalDate;
import java.util.Optional;
import java.util.Set;
import java.util.UUID;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;
import org.springframework.dao.DataIntegrityViolationException;

@ExtendWith(MockitoExtension.class)
class ApprenticeRegistrationServiceTest {

  @Mock ApprenticeRepository apprentices;
  @Mock SchoolRepository schools;
  @Mock EmployeeDirectory directory;

  private final UUID school = UUID.randomUUID();
  private final UUID master = UUID.randomUUID();
  private final UUID account = UUID.randomUUID();
  private ApprenticeRegistrationService service;

  @BeforeEach
  void setUp() {
    service = new ApprenticeRegistrationService(apprentices, schools, directory);
  }

  /** AP01 of the test data set: contract covering 2030 (Part 4 §2). */
  private Registration camille(LocalDate start, LocalDate end) {
    return new Registration(account, " Camille ", "Martin", "camille.martin@sigl.test", start, end, "DSI", school, master);
  }

  private Registration camille() {
    return camille(LocalDate.of(2030, 1, 1), LocalDate.of(2030, 12, 31));
  }

  private void validReferences() {
    when(schools.existsById(school)).thenReturn(true);
    when(directory.realmRolesOf(account)).thenReturn(Optional.of(Set.of("APPRENTICE")));
    when(directory.realmRolesOf(master)).thenReturn(Optional.of(Set.of("MASTER")));
  }

  @Test
  void createsTheFileLinkedToTheApprenticesAccount() {
    validReferences();
    when(apprentices.saveAndFlush(any())).thenAnswer(call -> call.getArgument(0));

    Apprentice file = service.register(camille());

    assertThat(file.getName()).isEqualTo("Camille Martin");
    assertThat(file.getUserId()).isEqualTo(account);
    assertThat(file.getSchoolId()).isEqualTo(school);
    assertThat(file.getMasterId()).isEqualTo(master);
    assertThat(file.getHostDepartment()).isEqualTo("DSI");
  }

  @Test
  void anAccountWithoutTheApprenticeRoleIsRefused() {
    when(schools.existsById(school)).thenReturn(true);
    when(directory.realmRolesOf(account)).thenReturn(Optional.of(Set.of("COLLABORATOR")));

    assertThatThrownBy(() -> service.register(camille())).isInstanceOf(InvalidRequestException.class);
    verify(apprentices, never()).saveAndFlush(any());
  }

  @Test
  void anUnknownAccountIsRefused() {
    when(schools.existsById(school)).thenReturn(true);
    when(directory.realmRolesOf(account)).thenReturn(Optional.empty());

    assertThatThrownBy(() -> service.register(camille())).isInstanceOf(InvalidRequestException.class);
  }

  @Test
  void anUnreachableKeycloakSavesNothing() {
    when(schools.existsById(school)).thenReturn(true);
    when(directory.realmRolesOf(account)).thenThrow(new ServiceUnavailableException("Keycloak down", null));

    assertThatThrownBy(() -> service.register(camille())).isInstanceOf(ServiceUnavailableException.class);
    verify(apprentices, never()).saveAndFlush(any());
  }

  @Test
  void anEmailAlreadyUsedIsAConflict() {
    when(schools.existsById(school)).thenReturn(true);
    when(apprentices.existsByEmailIgnoreCase("camille.martin@sigl.test")).thenReturn(true);

    assertThatThrownBy(() -> service.register(camille())).isInstanceOf(AlreadyExistsException.class);
    verifyNoInteractions(directory);
  }

  @Test
  void anAccountThatAlreadyHasAFileIsAConflict() {
    when(schools.existsById(school)).thenReturn(true);
    when(apprentices.existsByUserId(account)).thenReturn(true);

    assertThatThrownBy(() -> service.register(camille())).isInstanceOf(AlreadyExistsException.class);
    verify(apprentices, never()).saveAndFlush(any());
  }

  @Test
  void aConcurrentRegistrationIsAConflict() {
    validReferences();
    when(apprentices.saveAndFlush(any())).thenThrow(new DataIntegrityViolationException("unique"));

    assertThatThrownBy(() -> service.register(camille())).isInstanceOf(AlreadyExistsException.class);
  }

  @Test
  void anEndDateNotAfterTheStartIsRefused() {
    assertThatThrownBy(() -> service.register(camille(LocalDate.of(2030, 6, 1), LocalDate.of(2030, 6, 1))))
        .isInstanceOf(InvalidRequestException.class);
    verifyNoInteractions(directory);
    verify(apprentices, never()).saveAndFlush(any());
  }

  @Test
  void aMasterWithoutTheMasterRoleIsRefused() {
    when(schools.existsById(school)).thenReturn(true);
    when(directory.realmRolesOf(account)).thenReturn(Optional.of(Set.of("APPRENTICE")));
    when(directory.realmRolesOf(master)).thenReturn(Optional.of(Set.of("SCHOOL")));

    assertThatThrownBy(() -> service.register(camille())).isInstanceOf(InvalidRequestException.class);
  }

  @Test
  void anUnknownSchoolIsRefused() {
    when(schools.existsById(school)).thenReturn(false);

    assertThatThrownBy(() -> service.register(camille())).isInstanceOf(InvalidRequestException.class);
  }

  @Test
  void theAccountIsRequired() {
    Registration noAccount =
        new Registration(null, "Camille", "Martin", "camille.martin@sigl.test", LocalDate.of(2030, 1, 1),
            LocalDate.of(2030, 12, 31), "DSI", school, master);

    assertThatThrownBy(() -> service.register(noAccount)).isInstanceOf(InvalidRequestException.class);
  }

  @Test
  void anInvalidEmailIsRefused() {
    Registration badEmail =
        new Registration(account, "Camille", "Martin", "camille", LocalDate.of(2030, 1, 1),
            LocalDate.of(2030, 12, 31), "DSI", school, master);

    assertThatThrownBy(() -> service.register(badEmail)).isInstanceOf(InvalidRequestException.class);
  }
}
