package com.sigl.apprentis.infrastructure;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;

import com.sigl.apprentis.domain.Apprentice;
import com.sigl.apprentis.domain.School;
import java.time.LocalDate;
import java.util.UUID;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.autoconfigure.jdbc.AutoConfigureTestDatabase;
import org.springframework.boot.test.autoconfigure.orm.jpa.DataJpaTest;
import org.springframework.dao.DataIntegrityViolationException;
import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.test.context.DynamicPropertyRegistry;
import org.springframework.test.context.DynamicPropertySource;
import org.testcontainers.containers.PostgreSQLContainer;
import org.testcontainers.junit.jupiter.Container;
import org.testcontainers.junit.jupiter.Testcontainers;

/** Runs the Flyway migrations and the contract rules of R01 on a real PostgreSQL. */
@DataJpaTest
@AutoConfigureTestDatabase(replace = AutoConfigureTestDatabase.Replace.NONE)
@Testcontainers
class ApprenticeRepositoryIntegrationTest {

  @Container static final PostgreSQLContainer<?> POSTGRES = new PostgreSQLContainer<>("postgres:16-alpine");

  @DynamicPropertySource
  static void datasource(DynamicPropertyRegistry registry) {
    registry.add("spring.datasource.url", POSTGRES::getJdbcUrl);
    registry.add("spring.datasource.username", POSTGRES::getUsername);
    registry.add("spring.datasource.password", POSTGRES::getPassword);
  }

  @Autowired ApprenticeRepository apprentices;
  @Autowired SchoolRepository schools;
  @Autowired JdbcTemplate jdbc;

  private UUID school;

  @BeforeEach
  void setUp() {
    school = schools.saveAndFlush(new School("ESEO " + UUID.randomUUID(), "Angers")).getId();
  }

  private Apprentice file(String email) {
    return Apprentice.register(
        "Camille Martin", email, LocalDate.of(2030, 1, 1), LocalDate.of(2030, 12, 31), "DSI", school,
        UUID.randomUUID(), UUID.randomUUID());
  }

  @Test
  void storesTheContractAndTheAccount() {
    Apprentice saved = apprentices.saveAndFlush(file("camille@sigl.test"));

    Apprentice read = apprentices.findById(saved.getId()).orElseThrow();
    assertThat(read.getContractStartDate()).isEqualTo(LocalDate.of(2030, 1, 1));
    assertThat(read.getHostDepartment()).isEqualTo("DSI");
    assertThat(read.getUserId()).isEqualTo(saved.getUserId());
  }

  @Test
  void findsAnEmailAlreadyUsedWhateverTheCase() {
    apprentices.saveAndFlush(file("camille@sigl.test"));

    assertThat(apprentices.existsByEmailIgnoreCase("CAMILLE@sigl.test")).isTrue();
    assertThat(apprentices.existsByEmailIgnoreCase("hugo@sigl.test")).isFalse();
  }

  @Test
  void theDatabaseRefusesASecondFileWithTheSameEmail() {
    apprentices.saveAndFlush(file("camille@sigl.test"));

    assertThatThrownBy(() -> apprentices.saveAndFlush(file("Camille@SIGL.test")))
        .isInstanceOf(DataIntegrityViolationException.class);
  }

  @Test
  void theDatabaseRefusesAContractThatEndsBeforeItStarts() {
    assertThatThrownBy(
            () ->
                jdbc.update(
                    "INSERT INTO apprentice (id, name, school_id, archived, contract_start_date, contract_end_date)"
                        + " VALUES (?, 'X', ?, false, DATE '2030-06-01', DATE '2030-01-01')",
                    UUID.randomUUID(),
                    school))
        .isInstanceOf(DataIntegrityViolationException.class);
  }
}
