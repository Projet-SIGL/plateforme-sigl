package com.sigl.apprentis.infrastructure;

import com.sigl.apprentis.domain.CalendarPeriod;
import java.time.LocalDate;
import java.util.List;
import java.util.UUID;
import org.springframework.data.jpa.repository.JpaRepository;

public interface CalendarPeriodRepository extends JpaRepository<CalendarPeriod, UUID> {
  List<CalendarPeriod> findByApprenticeIdOrderByStartDate(UUID apprenticeId);

  /** Periods that overlap [from, to]: they start on or before `to` and end on or after `from`. */
  List<CalendarPeriod> findByApprenticeIdAndStartDateLessThanEqualAndEndDateGreaterThanEqualOrderByStartDate(
      UUID apprenticeId, LocalDate to, LocalDate from);
}
