package com.sigl.apprentis.infrastructure;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;

import com.sigl.apprentis.domain.ContactPosition;
import com.sigl.apprentis.domain.SchoolContact;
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

/** Runs the Flyway migrations and the contact queries on a real PostgreSQL. */
@DataJpaTest
@AutoConfigureTestDatabase(replace = AutoConfigureTestDatabase.Replace.NONE)
@Testcontainers
class SchoolContactRepositoryIntegrationTest {

  @Container static final PostgreSQLContainer<?> POSTGRES = new PostgreSQLContainer<>("postgres:16-alpine");

  @DynamicPropertySource
  static void datasource(DynamicPropertyRegistry registry) {
    registry.add("spring.datasource.url", POSTGRES::getJdbcUrl);
    registry.add("spring.datasource.username", POSTGRES::getUsername);
    registry.add("spring.datasource.password", POSTGRES::getPassword);
  }

  @Autowired SchoolContactRepository contacts;
  @Autowired JdbcTemplate jdbc;

  private UUID school;
  private UUID otherSchool;

  @BeforeEach
  void setUp() {
    school = newSchool();
    otherSchool = newSchool();
  }

  @Test
  void listsOnlyTheContactsOfTheSchool() {
    SchoolContact tutor = contacts.save(contact(school, UUID.randomUUID(), "Bob"));
    SchoolContact registrar = contacts.save(contact(school, UUID.randomUUID(), "Alice"));
    contacts.save(contact(otherSchool, UUID.randomUUID(), "Carol"));

    assertThat(contacts.findBySchoolIdOrderByNameAsc(school))
        .extracting(SchoolContact::getId)
        .containsExactly(registrar.getId(), tutor.getId());
  }

  @Test
  void knowsWhetherASchoolExists() {
    assertThat(contacts.schoolExists(school)).isTrue();
    assertThat(contacts.schoolExists(UUID.randomUUID())).isFalse();
  }

  @Test
  void anAccountBelongsToOneContactOnly() {
    UUID account = UUID.randomUUID();
    contacts.saveAndFlush(contact(school, account, "Alice"));

    assertThatThrownBy(() -> contacts.saveAndFlush(contact(otherSchool, account, "Alice bis")))
        .isInstanceOf(DataIntegrityViolationException.class);
  }

  @Test
  void findsAnEmailAlreadyUsedWhateverTheCase() {
    contacts.saveAndFlush(contact(school, UUID.randomUUID(), "Alice"));

    assertThat(contacts.existsByEmailIgnoreCase("ALICE@school.fr")).isTrue();
    assertThat(contacts.existsByEmailIgnoreCase("bob@school.fr")).isFalse();
  }

  @Test
  void findsAnAccountAlreadyUsedByAContact() {
    UUID account = UUID.randomUUID();
    contacts.saveAndFlush(contact(school, account, "Alice"));

    assertThat(contacts.existsByUserId(account)).isTrue();
    assertThat(contacts.existsByUserId(UUID.randomUUID())).isFalse();
  }

  @Test
  void thePositionIsCheckedByTheDatabase() {
    assertThatThrownBy(
            () ->
                jdbc.update(
                    "INSERT INTO school_contact (id, school_id, name, email, user_id, position)"
                        + " VALUES (?, ?, 'X', 'x@school.fr', ?, 'DEAN')",
                    UUID.randomUUID(),
                    school,
                    UUID.randomUUID()))
        .isInstanceOf(DataIntegrityViolationException.class);
  }

  private UUID newSchool() {
    UUID id = UUID.randomUUID();
    jdbc.update("INSERT INTO school (id, name) VALUES (?, ?)", id, "School " + id);
    return id;
  }

  private static SchoolContact contact(UUID schoolId, UUID account, String name) {
    String email = name.toLowerCase().replace(' ', '.') + "@school.fr";
    return new SchoolContact(schoolId, account, ContactPosition.ACADEMIC_TUTOR, name, email, null);
  }
}
