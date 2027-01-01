package com.sigl.projets.infrastructure;

import java.sql.Date;
import java.time.LocalDate;
import java.util.UUID;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.autoconfigure.jdbc.AutoConfigureTestDatabase;
import org.springframework.boot.test.autoconfigure.orm.jpa.DataJpaTest;
import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.test.context.DynamicPropertyRegistry;
import org.springframework.test.context.DynamicPropertySource;
import org.testcontainers.containers.PostgreSQLContainer;

/**
 * Runs the Flyway migrations on a real PostgreSQL: indexes, CHECK constraints and triggers do not
 * exist in the mocked tests. Loading the context also validates the JPA mapping against the
 * migrated schema ({@code ddl-auto: validate}).
 */
@DataJpaTest
@AutoConfigureTestDatabase(replace = AutoConfigureTestDatabase.Replace.NONE)
abstract class PostgresMigrationTest {

  // Started once and shared by every migration test class; Ryuk removes it after the JVM exits.
  static final PostgreSQLContainer<?> POSTGRES = new PostgreSQLContainer<>("postgres:16-alpine");

  static {
    POSTGRES.start();
  }

  @DynamicPropertySource
  static void datasource(DynamicPropertyRegistry registry) {
    registry.add("spring.datasource.url", POSTGRES::getJdbcUrl);
    registry.add("spring.datasource.username", POSTGRES::getUsername);
    registry.add("spring.datasource.password", POSTGRES::getPassword);
  }

  @Autowired JdbcTemplate jdbc;

  /** Inserts a project with plain SQL so that only the database rules apply, not the domain ones. */
  UUID insertProject(String name, LocalDate startDate, LocalDate endDate) {
    UUID id = UUID.randomUUID();
    jdbc.update(
        """
        INSERT INTO project (id, manager_id, name, status, description, client,
                             start_date, end_date, visibility_level)
        VALUES (?, ?, ?, 'DRAFT', 'description', 'client', ?, ?, 'INTERNAL_PUBLIC')
        """,
        id,
        UUID.randomUUID(),
        name,
        Date.valueOf(startDate),
        Date.valueOf(endDate));
    return id;
  }
}
