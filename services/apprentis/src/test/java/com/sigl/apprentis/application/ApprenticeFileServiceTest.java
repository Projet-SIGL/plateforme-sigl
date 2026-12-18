package com.sigl.apprentis.application;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;
import static org.mockito.Mockito.when;

import com.sigl.apprentis.application.ApprenticeFileService.FileReader;
import com.sigl.apprentis.domain.Apprentice;
import com.sigl.apprentis.domain.ForbiddenActionException;
import com.sigl.apprentis.domain.NotFoundException;
import com.sigl.apprentis.infrastructure.ApprenticeRepository;
import java.util.Optional;
import java.util.UUID;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;

@ExtendWith(MockitoExtension.class)
class ApprenticeFileServiceTest {

  @Mock ApprenticeRepository apprentices;

  private final UUID master = UUID.randomUUID();
  private final UUID account = UUID.randomUUID();
  private final Apprentice ap01 = new Apprentice("AP01", UUID.randomUUID(), master, account);
  private final Apprentice ap02 = new Apprentice("AP02", UUID.randomUUID(), UUID.randomUUID(), UUID.randomUUID());

  private ApprenticeFileService service() {
    return new ApprenticeFileService(apprentices);
  }

  @Test
  void theMasterReadsTheFileOfTheirApprentice() {
    when(apprentices.findById(ap01.getId())).thenReturn(Optional.of(ap01));

    assertThat(service().read(new FileReader(master, false), ap01.getId())).isSameAs(ap01);
  }

  @Test
  void theMasterCannotReadAnotherApprenticesFile() {
    when(apprentices.findById(ap02.getId())).thenReturn(Optional.of(ap02));

    assertThatThrownBy(() -> service().read(new FileReader(master, false), ap02.getId()))
        .isInstanceOf(ForbiddenActionException.class);
  }

  @Test
  void anUnknownFileGetsTheSameRefusalAsAnotherOne() {
    UUID unknown = UUID.randomUUID();
    when(apprentices.findById(unknown)).thenReturn(Optional.empty());

    assertThatThrownBy(() -> service().read(new FileReader(master, false), unknown))
        .isInstanceOf(ForbiddenActionException.class);
  }

  @Test
  void theApprenticeReadsTheirOwnFile() {
    when(apprentices.findById(ap01.getId())).thenReturn(Optional.of(ap01));

    assertThat(service().read(new FileReader(account, false), ap01.getId())).isSameAs(ap01);
  }

  @Test
  void anAccountWithoutIdReadsNothing() {
    Apprentice noMaster = new Apprentice("AP03", UUID.randomUUID(), null);
    when(apprentices.findById(noMaster.getId())).thenReturn(Optional.of(noMaster));

    assertThatThrownBy(() -> service().read(new FileReader(null, false), noMaster.getId()))
        .isInstanceOf(ForbiddenActionException.class);
  }

  @Test
  void hrReadsAnyFile() {
    when(apprentices.findById(ap02.getId())).thenReturn(Optional.of(ap02));

    assertThat(service().read(new FileReader(UUID.randomUUID(), true), ap02.getId())).isSameAs(ap02);
  }

  @Test
  void hrGetsNotFoundForAnUnknownFile() {
    UUID unknown = UUID.randomUUID();
    when(apprentices.findById(unknown)).thenReturn(Optional.empty());

    assertThatThrownBy(() -> service().read(new FileReader(UUID.randomUUID(), true), unknown))
        .isInstanceOf(NotFoundException.class);
  }
}
