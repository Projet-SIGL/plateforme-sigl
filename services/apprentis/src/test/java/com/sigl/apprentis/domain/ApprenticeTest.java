package com.sigl.apprentis.domain;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;

import java.util.UUID;
import org.junit.jupiter.api.Test;
import org.springframework.test.util.ReflectionTestUtils;

class ApprenticeTest {

  @Test
  void keepsASingleActiveMaster() {
    Apprentice alice = new Apprentice("Alice", UUID.randomUUID(), UUID.randomUUID());
    UUID next = UUID.randomUUID();

    alice.assignMaster(next);

    assertThat(alice.getMasterId()).isEqualTo(next);
  }

  @Test
  void anArchivedFileCannotChangeMaster() {
    UUID previous = UUID.randomUUID();
    Apprentice alice = new Apprentice("Alice", UUID.randomUUID(), previous);
    // Archiving comes with its own story (R09); the flag is set directly here.
    ReflectionTestUtils.setField(alice, "archived", true);

    assertThatThrownBy(() -> alice.assignMaster(UUID.randomUUID()))
        .isInstanceOf(IllegalTransitionException.class);
    assertThat(alice.getMasterId()).isEqualTo(previous);
  }
}
