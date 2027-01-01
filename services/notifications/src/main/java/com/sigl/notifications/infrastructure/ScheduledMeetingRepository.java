package com.sigl.notifications.infrastructure;

import com.sigl.notifications.domain.ScheduledMeeting;
import java.time.Instant;
import java.util.List;
import org.springframework.data.mongodb.repository.MongoRepository;
import org.springframework.data.mongodb.repository.Query;

public interface ScheduledMeetingRepository extends MongoRepository<ScheduledMeeting, String> {

  /** Meetings starting from {@code from} (included) to {@code to} (excluded). */
  @Query("{ 'startAt': { $gte: ?0, $lt: ?1 } }")
  List<ScheduledMeeting> findStartingBetween(Instant from, Instant to);
}
