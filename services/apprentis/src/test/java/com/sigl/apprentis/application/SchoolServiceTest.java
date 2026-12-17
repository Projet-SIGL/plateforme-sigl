package com.sigl.apprentis.application;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.never;
import static org.mockito.Mockito.times;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

import com.sigl.apprentis.domain.SchoolAlreadyExistsException;
import com.sigl.apprentis.domain.AlreadyExistsException;
import com.sigl.apprentis.domain.InvalidRequestException;
import com.sigl.apprentis.domain.School;
import com.sigl.apprentis.infrastructure.SchoolRepository;
import java.util.List;
import java.util.Optional;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;
import org.springframework.dao.DataIntegrityViolationException;

@ExtendWith(MockitoExtension.class)
class SchoolServiceTest {

  @Mock SchoolRepository schools;

  private SchoolService service() {
    return new SchoolService(schools);
  }

  @Test
  void createsASchoolWithTrimmedFields() {
    when(schools.findBySameName("ESEO")).thenReturn(Optional.empty());
    when(schools.saveAndFlush(any())).thenAnswer(call -> call.getArgument(0));

    School school = service().create("  ESEO ", " 10 bd Jean Jeanneteau, Angers ");

    assertThat(school.getId()).isNotNull();
    assertThat(school.getName()).isEqualTo("ESEO");
    assertThat(school.getAddress()).isEqualTo("10 bd Jean Jeanneteau, Angers");
  }

  @Test
  void refusesASchoolWithTheSameName() {
    School existing = new School("ESEO", "Angers");
    when(schools.findBySameName("eseo")).thenReturn(Optional.of(existing));

    assertThatThrownBy(() -> service().create("eseo", "Angers"))
        .isInstanceOfSatisfying(
            SchoolAlreadyExistsException.class, e -> assertThat(e.getExisting()).isSameAs(existing));
    verify(schools, never()).saveAndFlush(any());
  }

  @Test
  void refusesTheDuplicateCreatedByAConcurrentRequest() {
    when(schools.findBySameName("ESEO")).thenReturn(Optional.empty());
    when(schools.saveAndFlush(any())).thenThrow(new DataIntegrityViolationException("unique"));

    assertThatThrownBy(() -> service().create("ESEO", "Angers"))
        .isInstanceOf(AlreadyExistsException.class)
        .isNotInstanceOf(SchoolAlreadyExistsException.class);
    verify(schools, times(1)).findBySameName("ESEO");
  }

  @Test
  void refusesABlankAddress() {
    assertThatThrownBy(() -> service().create("ESEO", "   "))
        .isInstanceOf(InvalidRequestException.class);
    verify(schools, never()).saveAndFlush(any());
  }

  @Test
  void searchesByPartOfTheName() {
    School eseo = new School("ESEO", "Angers");
    when(schools.findByNameContainingIgnoreCaseOrderByNameAsc("es")).thenReturn(List.of(eseo));

    assertThat(service().search(" es ")).containsExactly(eseo);
  }

  @Test
  void listsEverySchoolWithoutSearchText() {
    when(schools.findByNameContainingIgnoreCaseOrderByNameAsc("")).thenReturn(List.of());

    assertThat(service().search(null)).isEmpty();
  }
}
