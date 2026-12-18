package com.sigl.apprentis.domain;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;

import java.util.Arrays;
import java.util.List;
import java.util.UUID;
import java.util.stream.IntStream;
import org.junit.jupiter.api.Test;

class ApprenticeProfileTest {

  private final Apprentice alice = new Apprentice("Alice", UUID.randomUUID(), null, UUID.randomUUID());

  @Test
  void keepsTheLabelsTrimmedInTheOrderEntered() {
    alice.completeProfile(List.of(" Java ", "Scrum"), List.of("React", "PostgreSQL"));

    assertThat(alice.getSkills()).containsExactly("Java", "Scrum");
    assertThat(alice.getTechnologies()).containsExactly("React", "PostgreSQL");
  }

  @Test
  void keepsALabelRepeatedWithAnotherCaseOnce() {
    alice.completeProfile(List.of("Java", "java", "JAVA "), List.of());

    assertThat(alice.getSkills()).containsExactly("Java");
  }

  @Test
  void aMissingListIsLeftUnchanged() {
    alice.completeProfile(List.of("Java"), List.of("React"));

    alice.completeProfile(null, List.of("Vue"));

    assertThat(alice.getSkills()).containsExactly("Java");
    assertThat(alice.getTechnologies()).containsExactly("Vue");
  }

  @Test
  void anEmptyListClearsIt() {
    alice.completeProfile(List.of("Java"), List.of("React"));

    alice.completeProfile(List.of(), null);

    assertThat(alice.getSkills()).isEmpty();
    assertThat(alice.getTechnologies()).containsExactly("React");
  }

  @Test
  void refusesARequestWithNeitherList() {
    assertThatThrownBy(() -> alice.completeProfile(null, null)).isInstanceOf(InvalidRequestException.class);
  }

  @Test
  void refusesABlankOrNullLabel() {
    assertThatThrownBy(() -> alice.completeProfile(List.of("  "), null))
        .isInstanceOf(InvalidRequestException.class);
    assertThatThrownBy(() -> alice.completeProfile(null, Arrays.asList("React", null)))
        .isInstanceOf(InvalidRequestException.class);
  }

  @Test
  void refusesALabelLongerThanTheLimit() {
    String tooLong = "x".repeat(Apprentice.MAX_LABEL_LENGTH + 1);

    assertThatThrownBy(() -> alice.completeProfile(List.of(tooLong), null))
        .isInstanceOf(InvalidRequestException.class);
  }

  @Test
  void refusesTooManyLabels() {
    List<String> many = IntStream.rangeClosed(0, Apprentice.MAX_LABELS).mapToObj(i -> "skill " + i).toList();

    assertThatThrownBy(() -> alice.completeProfile(many, null)).isInstanceOf(InvalidRequestException.class);
    assertThat(alice.getSkills()).isEmpty();
  }

  @Test
  void anInvalidRequestChangesNothing() {
    alice.completeProfile(List.of("Java"), List.of("React"));

    assertThatThrownBy(() -> alice.completeProfile(List.of("Scrum"), List.of(" ")))
        .isInstanceOf(InvalidRequestException.class);

    assertThat(alice.getSkills()).containsExactly("Java");
  }
}
