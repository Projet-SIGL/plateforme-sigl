package com.sigl.apprentis.application;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.never;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

import com.sigl.apprentis.domain.Apprentice;
import com.sigl.apprentis.domain.ForbiddenActionException;
import com.sigl.apprentis.domain.NotFoundException;
import com.sigl.apprentis.infrastructure.ApprenticeRepository;
import java.util.List;
import java.util.Optional;
import java.util.UUID;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;

@ExtendWith(MockitoExtension.class)
class ApprenticeProfileServiceTest {

  @Mock ApprenticeRepository apprentices;

  private final UUID account = UUID.randomUUID();
  private final Apprentice alice = new Apprentice("Alice", UUID.randomUUID(), null, account);

  private ApprenticeProfileService service() {
    return new ApprenticeProfileService(apprentices);
  }

  @Test
  void theApprenticeCompletesTheirOwnProfile() {
    when(apprentices.findById(alice.getId())).thenReturn(Optional.of(alice));
    when(apprentices.save(alice)).thenReturn(alice);

    Apprentice saved = service().complete(alice.getId(), account, List.of("Java"), List.of("React"));

    assertThat(saved.getSkills()).containsExactly("Java");
    assertThat(saved.getTechnologies()).containsExactly("React");
  }

  @Test
  void anotherApprenticeCannotEditTheProfile() {
    when(apprentices.findById(alice.getId())).thenReturn(Optional.of(alice));

    assertThatThrownBy(() -> service().complete(alice.getId(), UUID.randomUUID(), List.of("Java"), null))
        .isInstanceOf(ForbiddenActionException.class);
    assertThat(alice.getSkills()).isEmpty();
    verify(apprentices, never()).save(any());
  }

  @Test
  void anotherApprenticeCannotReadTheProfile() {
    when(apprentices.findById(alice.getId())).thenReturn(Optional.of(alice));

    assertThatThrownBy(() -> service().read(alice.getId(), UUID.randomUUID()))
        .isInstanceOf(ForbiddenActionException.class);
  }

  @Test
  void anAccountWithoutSubjectIsNotTheOwner() {
    when(apprentices.findById(alice.getId())).thenReturn(Optional.of(alice));

    assertThatThrownBy(() -> service().read(alice.getId(), null)).isInstanceOf(ForbiddenActionException.class);
  }

  @Test
  void anUnknownFileIsNotFound() {
    UUID id = UUID.randomUUID();
    when(apprentices.findById(id)).thenReturn(Optional.empty());

    assertThatThrownBy(() -> service().complete(id, account, List.of(), null))
        .isInstanceOf(NotFoundException.class);
  }
}
