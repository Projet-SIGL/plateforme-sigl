package com.sigl.apprentis.infrastructure;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;

import com.sigl.apprentis.domain.School;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.autoconfigure.jdbc.AutoConfigureTestDatabase;
import org.springframework.boot.test.autoconfigure.orm.jpa.DataJpaTest;
import org.springframework.dao.DataIntegrityViolationException;
import org.springframework.test.context.DynamicPropertyRegistry;
import org.springframework.test.context.DynamicPropertySource;
import org.testcontainers.containers.PostgreSQLContainer;
import org.testcontainers.junit.jupiter.Container;
import org.testcontainers.junit.jupiter.Testcontainers;

/** Runs the Flyway migrations and the school queries on a real PostgreSQL. */
@DataJpaTest
@AutoConfigureTestDatabase(replace = AutoConfigureTestDatabase.Replace.NONE)
@Testcontainers
class SchoolRepositoryIntegrationTest {

  @Container static final PostgreSQLContainer<?> POSTGRES = new PostgreSQLContainer<>("postgres:16-alpine");

  @DynamicPropertySource
  static void datasource(DynamicPropertyRegistry registry) {
    registry.add("spring.datasource.url", POSTGRES::getJdbcUrl);
    registry.add("spring.datasource.username", POSTGRES::getUsername);
    registry.add("spring.datasource.password", POSTGRES::getPassword);
  }

  @Autowired SchoolRepository schools;

  @Test
  void findsTheSameNameWhateverTheCaseAndSpaces() {
    School eseo = schools.saveAndFlush(new School("ESEO", "Angers"));

    assertThat(schools.findBySameName(" eseo ")).map(School::getId).contains(eseo.getId());
    assertThat(schools.findBySameName("ENSIM")).isEmpty();
  }

  @Test
  void theDatabaseRefusesASecondSchoolWithTheSameName() {
    schools.saveAndFlush(new School("ESEO", "Angers"));

    assertThatThrownBy(() -> schools.saveAndFlush(new School("Eseo", "Paris")))
        .isInstanceOf(DataIntegrityViolationException.class);
  }

  @Test
  void searchesByPartOfTheNameInAlphabeticalOrder() {
    schools.saveAndFlush(new School("ESEO", "Angers"));
    schools.saveAndFlush(new School("ENSIM", "Le Mans"));
    schools.saveAndFlush(new School("IUT de Laval", "Laval"));

    assertThat(schools.findByNameContainingIgnoreCaseOrderByNameAsc("es"))
        .extracting(School::getName)
        .containsExactly("ESEO");
    assertThat(schools.findByNameContainingIgnoreCaseOrderByNameAsc(""))
        .extracting(School::getName)
        .containsExactly("ENSIM", "ESEO", "IUT de Laval");
  }
}
