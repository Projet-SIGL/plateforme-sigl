package com.sigl.apprentis.infrastructure;

import static org.assertj.core.api.Assertions.assertThat;

import com.sigl.apprentis.domain.Apprentice;
import com.sigl.apprentis.domain.CalendarPeriod;
import com.sigl.apprentis.domain.PeriodType;
import java.time.LocalDate;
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

/** Runs the Flyway migrations and the calendar queries on a real PostgreSQL. */
@DataJpaTest
@AutoConfigureTestDatabase(replace = AutoConfigureTestDatabase.Replace.NONE)
@Testcontainers
class CalendarRepositoryIntegrationTest {

  @Container static final PostgreSQLContainer<?> POSTGRES = new PostgreSQLContainer<>("postgres:16-alpine");

  @DynamicPropertySource
  static void datasource(DynamicPropertyRegistry registry) {
    registry.add("spring.datasource.url", POSTGRES::getJdbcUrl);
    registry.add("spring.datasource.username", POSTGRES::getUsername);
    registry.add("spring.datasource.password", POSTGRES::getPassword);
  }

  @Autowired ApprenticeRepository apprentices;
  @Autowired CalendarPeriodRepository periods;
  @Autowired JdbcTemplate jdbc;

  private final UUID account = UUID.randomUUID();
  private Apprentice alice;

  @BeforeEach
  void setUp() {
    UUID school = UUID.randomUUID();
    jdbc.update("INSERT INTO school (id, name) VALUES (?, ?)", school, "ESEO " + school);
    alice = apprentices.save(new Apprentice("Alice", school, null, account));
    periods.save(new CalendarPeriod(alice.getId(), PeriodType.COMPANY, LocalDate.of(2027, 5, 10), LocalDate.of(2027, 5, 21)));
    periods.save(new CalendarPeriod(alice.getId(), PeriodType.EXAM, LocalDate.of(2027, 5, 20), LocalDate.of(2027, 5, 21)));
    periods.save(new CalendarPeriod(alice.getId(), PeriodType.CLASS, LocalDate.of(2027, 5, 24), LocalDate.of(2027, 6, 4)));
  }

  @Test
  void findsTheApprenticeOfAKeycloakAccount() {
    assertThat(apprentices.findByUserId(account)).map(Apprentice::getId).contains(alice.getId());
    assertThat(apprentices.findByUserId(UUID.randomUUID())).isEmpty();
  }

  @Test
  void readsOnlyThePeriodsThatOverlapTheWeek() {
    var week =
        periods.findByApprenticeIdAndStartDateLessThanEqualAndEndDateGreaterThanEqualOrderByStartDate(
            alice.getId(), LocalDate.of(2027, 5, 23), LocalDate.of(2027, 5, 17));

    assertThat(week).extracting(CalendarPeriod::getType).containsExactly(PeriodType.COMPANY, PeriodType.EXAM);
  }

  @Test
  void includesPeriodsThatTouchTheBounds() {
    var lastDay =
        periods.findByApprenticeIdAndStartDateLessThanEqualAndEndDateGreaterThanEqualOrderByStartDate(
            alice.getId(), LocalDate.of(2027, 5, 24), LocalDate.of(2027, 5, 21));

    assertThat(lastDay).extracting(CalendarPeriod::getType)
        .containsExactly(PeriodType.COMPANY, PeriodType.EXAM, PeriodType.CLASS);
  }
}
