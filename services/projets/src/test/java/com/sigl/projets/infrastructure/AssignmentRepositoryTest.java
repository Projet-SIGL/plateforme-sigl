package com.sigl.projets.infrastructure;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;

import com.sigl.projets.domain.Assignment;
import com.sigl.projets.domain.AssignmentStatus;
import com.sigl.projets.domain.Project;
import com.sigl.projets.domain.VisibilityLevel;
import java.time.LocalDate;
import java.util.EnumSet;
import java.util.List;
import java.util.UUID;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.autoconfigure.jdbc.AutoConfigureTestDatabase;
import org.springframework.boot.test.autoconfigure.orm.jpa.DataJpaTest;
import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.test.context.DynamicPropertyRegistry;
import org.springframework.test.context.DynamicPropertySource;
import org.testcontainers.containers.PostgreSQLContainer;
import org.testcontainers.junit.jupiter.Container;
import org.testcontainers.junit.jupiter.Testcontainers;

/** Runs the Flyway migrations and the overlap query on a real PostgreSQL. */
@DataJpaTest
@AutoConfigureTestDatabase(replace = AutoConfigureTestDatabase.Replace.NONE)
@Testcontainers
class AssignmentRepositoryTest {

  @Container
  static final PostgreSQLContainer<?> POSTGRES = new PostgreSQLContainer<>("postgres:16-alpine");

  @DynamicPropertySource
  static void database(DynamicPropertyRegistry registry) {
    registry.add("spring.datasource.url", POSTGRES::getJdbcUrl);
    registry.add("spring.datasource.username", POSTGRES::getUsername);
    registry.add("spring.datasource.password", POSTGRES::getPassword);
  }

  private static final LocalDate JAN_5 = LocalDate.of(2027, 1, 5);
  private static final LocalDate APR_30 = LocalDate.of(2027, 4, 30);
  private static final EnumSet<AssignmentStatus> COUNTED =
      EnumSet.of(AssignmentStatus.PROPOSED, AssignmentStatus.VALIDATED);

  @Autowired ProjectRepository projects;
  @Autowired AssignmentRepository assignments;
  @Autowired JdbcTemplate jdbc;

  private Project project;
  private final UUID apprentice = UUID.randomUUID();

  @BeforeEach
  void setUp() {
    project = projects.save(
            Project.create(
                UUID.randomUUID(),
                "Platform",
                "Internal platform",
                "SIGL",
                LocalDate.of(2026, 9, 1),
                LocalDate.of(2027, 6, 30),
                VisibilityLevel.INTERNAL_PUBLIC));
  }

  private Assignment save(int rate, LocalDate from, LocalDate to) {
    return assignments.saveAndFlush(
        new Assignment(project.getId(), apprentice, "Dev", rate, from, to));
  }

  @Test
  void findsTheAssignmentsThatShareADayWithThePeriod() {
    Assignment january = save(40, JAN_5, LocalDate.of(2027, 1, 31));
    Assignment lastDayOfMarch = save(30, LocalDate.of(2027, 3, 1), LocalDate.of(2027, 3, 31));
    save(20, LocalDate.of(2027, 5, 1), LocalDate.of(2027, 5, 31));

    List<Assignment> found =
        assignments.findOverlapping(
            apprentice, COUNTED, LocalDate.of(2027, 1, 31), LocalDate.of(2027, 3, 1));

    assertThat(found)
        .extracting(Assignment::getId)
        .containsExactlyInAnyOrder(january.getId(), lastDayOfMarch.getId());
  }

  @Test
  void leavesOutOtherApprenticesAndStatesThatDoNotCount() {
    Assignment rejected = save(50, JAN_5, APR_30);
    rejected.reject();
    assignments.saveAndFlush(rejected);
    assignments.saveAndFlush(
        new Assignment(project.getId(), UUID.randomUUID(), "Dev", 50, JAN_5, APR_30));

    assertThat(assignments.findOverlapping(apprentice, COUNTED, JAN_5, APR_30)).isEmpty();
  }

  @Test
  void theDatabaseRejectsARateAboveOneHundred() {
    Assignment assignment = save(50, JAN_5, APR_30);

    assertThatThrownBy(
            () ->
                jdbc.update(
                    "UPDATE assignment SET assignment_rate = 101 WHERE id = ?", assignment.getId()))
        .hasMessageContaining("assignment_assignment_rate_check");
  }

  @Test
  void theDatabaseRejectsAnUnknownStatus() {
    Assignment assignment = save(50, JAN_5, APR_30);

    assertThatThrownBy(
            () ->
                jdbc.update(
                    "UPDATE assignment SET status = 'CANCELLED' WHERE id = ?", assignment.getId()))
        .hasMessageContaining("assignment_status_check");
  }
}
