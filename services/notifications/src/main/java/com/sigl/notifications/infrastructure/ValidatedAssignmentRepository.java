package com.sigl.notifications.infrastructure;

import com.sigl.notifications.domain.ValidatedAssignment;
import java.time.LocalDate;
import java.util.List;
import java.util.UUID;
import org.springframework.data.mongodb.repository.MongoRepository;
import org.springframework.data.mongodb.repository.Query;

public interface ValidatedAssignmentRepository extends MongoRepository<ValidatedAssignment, UUID> {

  /** Assignments ending in the period, both bounds included. */
  @Query("{ 'endDate': { $gte: ?0, $lte: ?1 } }")
  List<ValidatedAssignment> findEndingBetween(LocalDate from, LocalDate to);
}
