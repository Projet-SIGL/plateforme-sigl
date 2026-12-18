package com.sigl.apprentis.infrastructure;

import static org.assertj.core.api.Assertions.assertThat;

import com.sigl.apprentis.domain.Apprentice;
import java.util.List;
import java.util.UUID;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.autoconfigure.jdbc.AutoConfigureTestDatabase;
import org.springframework.boot.test.autoconfigure.orm.jpa.DataJpaTest;
import org.springframework.boot.test.autoconfigure.orm.jpa.TestEntityManager;
import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.test.context.DynamicPropertyRegistry;
import org.springframework.test.context.DynamicPropertySource;
import org.testcontainers.containers.PostgreSQLContainer;
import org.testcontainers.junit.jupiter.Container;
import org.testcontainers.junit.jupiter.Testcontainers;

/** The profile survives a reload from PostgreSQL, in the order entered (RT-38). */
@DataJpaTest
@AutoConfigureTestDatabase(replace = AutoConfigureTestDatabase.Replace.NONE)
@Testcontainers
class ApprenticeProfileIntegrationTest {

  @Container static final PostgreSQLContainer<?> POSTGRES = new PostgreSQLContainer<>("postgres:16-alpine");

  @DynamicPropertySource
  static void datasource(DynamicPropertyRegistry registry) {
    registry.add("spring.datasource.url", POSTGRES::getJdbcUrl);
    registry.add("spring.datasource.username", POSTGRES::getUsername);
    registry.add("spring.datasource.password", POSTGRES::getPassword);
  }

  @Autowired ApprenticeRepository apprentices;
  @Autowired TestEntityManager entities;
  @Autowired JdbcTemplate jdbc;

  @Test
  void theProfileIsKeptAfterAReload() {
    UUID school = UUID.randomUUID();
    jdbc.update("INSERT INTO school (id, name) VALUES (?, 'ESEO')", school);
    Apprentice alice = new Apprentice("Alice", school, null, UUID.randomUUID());
    alice.completeProfile(List.of("Scrum", "Java"), List.of("React"));
    apprentices.saveAndFlush(alice);
    entities.clear();

    Apprentice reloaded = apprentices.findById(alice.getId()).orElseThrow();
    reloaded.completeProfile(null, List.of("React", "PostgreSQL"));
    apprentices.saveAndFlush(reloaded);
    entities.clear();

    Apprentice again = apprentices.findById(alice.getId()).orElseThrow();
    assertThat(again.getSkills()).containsExactly("Scrum", "Java");
    assertThat(again.getTechnologies()).containsExactly("React", "PostgreSQL");
  }
}
