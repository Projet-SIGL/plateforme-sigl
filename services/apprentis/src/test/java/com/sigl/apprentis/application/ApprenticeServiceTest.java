package com.sigl.apprentis.application;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.never;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.verifyNoInteractions;
import static org.mockito.Mockito.when;

import com.sigl.apprentis.application.ApprenticeService.Viewer;
import com.sigl.apprentis.domain.Apprentice;
import java.util.Set;
import java.util.Optional;
import com.sigl.apprentis.domain.ServiceUnavailableException;
import com.sigl.apprentis.domain.NotFoundException;
import com.sigl.apprentis.domain.InvalidRequestException;
import com.sigl.apprentis.domain.IllegalTransitionException;
import com.sigl.apprentis.domain.ForbiddenActionException;
import com.sigl.apprentis.infrastructure.ApprenticeRepository;
import java.util.List;
import java.util.UUID;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;
import org.springframework.test.util.ReflectionTestUtils;

@ExtendWith(MockitoExtension.class)
class ApprenticeServiceTest {

  @Mock ApprenticeRepository apprentices;
  @Mock EmployeeDirectory directory;

  private final UUID school = UUID.randomUUID();

  @Test
  void aSchoolContactOnlySearchesItsOwnSchool() {
    Apprentice mine = new Apprentice("Alice", school, null);
    when(apprentices.findByArchivedFalseAndSchoolIdAndNameContainingIgnoreCase(school, "al"))
        .thenReturn(List.of(mine));

    assertThat(new ApprenticeService(apprentices, directory).search(new Viewer(true, school), " al "))
        .containsExactly(mine);
  }

  @Test
  void aSchoolContactWithoutSchoolIsRefused() {
    assertThatThrownBy(() -> new ApprenticeService(apprentices, directory).search(new Viewer(true, null), null))
        .isInstanceOf(ForbiddenActionException.class);
  }

  @Test
  void staffSearchesEveryActiveApprentice() {
    Apprentice any = new Apprentice("Bob", UUID.randomUUID(), null);
    when(apprentices.findByArchivedFalseAndNameContainingIgnoreCase("")).thenReturn(List.of(any));

    assertThat(new ApprenticeService(apprentices, directory).search(new Viewer(false, null), null))
        .containsExactly(any);
  }

  private ApprenticeService service() {
    return new ApprenticeService(apprentices, directory);
  }

  @Test
  void hrDesignatesAnEmployeeHoldingTheMasterRole() {
    Apprentice alice = new Apprentice("Alice", school, null);
    UUID master = UUID.randomUUID();
    when(apprentices.findById(alice.getId())).thenReturn(Optional.of(alice));
    when(directory.realmRolesOf(master)).thenReturn(Optional.of(Set.of("MASTER", "COLLABORATOR")));
    when(apprentices.save(alice)).thenReturn(alice);

    assertThat(service().assignMaster(alice.getId(), master).getMasterId()).isEqualTo(master);
  }

  @Test
  void aNewMasterReplacesThePreviousOne() {
    UUID previous = UUID.randomUUID();
    UUID next = UUID.randomUUID();
    Apprentice alice = new Apprentice("Alice", school, previous);
    when(apprentices.findById(alice.getId())).thenReturn(Optional.of(alice));
    when(directory.realmRolesOf(next)).thenReturn(Optional.of(Set.of("MASTER")));
    when(apprentices.save(alice)).thenReturn(alice);

    assertThat(service().assignMaster(alice.getId(), next).getMasterId()).isEqualTo(next);
  }

  @Test
  void aSchoolContactCannotBeTheMaster() {
    Apprentice alice = new Apprentice("Alice", school, null);
    UUID contact = UUID.randomUUID();
    when(apprentices.findById(alice.getId())).thenReturn(Optional.of(alice));
    when(directory.realmRolesOf(contact)).thenReturn(Optional.of(Set.of("SCHOOL")));

    assertThatThrownBy(() -> service().assignMaster(alice.getId(), contact))
        .isInstanceOf(InvalidRequestException.class);
    assertThat(alice.getMasterId()).isNull();
    verify(apprentices, never()).save(any());
  }

  @Test
  void anEmployeeWithoutTheMasterRoleCannotBeTheMaster() {
    Apprentice alice = new Apprentice("Alice", school, null);
    UUID collaborator = UUID.randomUUID();
    when(apprentices.findById(alice.getId())).thenReturn(Optional.of(alice));
    when(directory.realmRolesOf(collaborator)).thenReturn(Optional.of(Set.of("COLLABORATOR")));

    assertThatThrownBy(() -> service().assignMaster(alice.getId(), collaborator))
        .isInstanceOf(InvalidRequestException.class);
  }

  @Test
  void anUnknownAccountCannotBeTheMaster() {
    Apprentice alice = new Apprentice("Alice", school, null);
    UUID unknown = UUID.randomUUID();
    when(apprentices.findById(alice.getId())).thenReturn(Optional.of(alice));
    when(directory.realmRolesOf(unknown)).thenReturn(Optional.empty());

    assertThatThrownBy(() -> service().assignMaster(alice.getId(), unknown))
        .isInstanceOf(InvalidRequestException.class);
  }

  @Test
  void anArchivedFileIsRefusedWithoutAskingKeycloak() {
    Apprentice alice = new Apprentice("Alice", school, null);
    ReflectionTestUtils.setField(alice, "archived", true);
    when(apprentices.findById(alice.getId())).thenReturn(Optional.of(alice));

    assertThatThrownBy(() -> service().assignMaster(alice.getId(), UUID.randomUUID()))
        .isInstanceOf(IllegalTransitionException.class);
    verifyNoInteractions(directory);
  }

  @Test
  void anUnknownApprenticeIsNotFound() {
    UUID id = UUID.randomUUID();
    when(apprentices.findById(id)).thenReturn(Optional.empty());

    assertThatThrownBy(() -> service().assignMaster(id, UUID.randomUUID()))
        .isInstanceOf(NotFoundException.class);
  }

  @Test
  void theMasterAccountIsRequired() {
    assertThatThrownBy(() -> service().assignMaster(UUID.randomUUID(), null))
        .isInstanceOf(InvalidRequestException.class);
  }

  @Test
  void anUnreachableDirectoryLeavesTheMasterUnchanged() {
    Apprentice alice = new Apprentice("Alice", school, null);
    UUID master = UUID.randomUUID();
    when(apprentices.findById(alice.getId())).thenReturn(Optional.of(alice));
    when(directory.realmRolesOf(master)).thenThrow(new ServiceUnavailableException("down", null));

    assertThatThrownBy(() -> service().assignMaster(alice.getId(), master))
        .isInstanceOf(ServiceUnavailableException.class);
    assertThat(alice.getMasterId()).isNull();
  }
}
