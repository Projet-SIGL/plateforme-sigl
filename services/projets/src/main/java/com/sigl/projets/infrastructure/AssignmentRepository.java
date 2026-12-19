package com.sigl.projets.infrastructure;

import com.sigl.projets.domain.Assignment;
import com.sigl.projets.domain.AssignmentStatus;
import java.time.LocalDate;
import java.util.Collection;
import java.util.List;
import java.util.UUID;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;

public interface AssignmentRepository extends JpaRepository<Assignment, UUID> {

  List<Assignment> findByProjectIdOrderByStartDate(UUID projectId);

  /** Assignments of an apprentice, in the given states, sharing a day with {@code [from, to]}. */
  @Query(
      """
      SELECT a FROM Assignment a
      WHERE a.apprenticeId = :apprenticeId
        AND a.status IN :statuses
        AND a.startDate <= :to
        AND a.endDate >= :from
      """)
  List<Assignment> findOverlapping(
      @Param("apprenticeId") UUID apprenticeId,
      @Param("statuses") Collection<AssignmentStatus> statuses,
      @Param("from") LocalDate from,
      @Param("to") LocalDate to);

  /** Every assignment in the given states sharing a day with {@code [from, to]} (story R07). */
  @Query(
      """
      SELECT a FROM Assignment a
      WHERE a.status IN :statuses
        AND a.startDate <= :to
        AND a.endDate >= :from
      ORDER BY a.apprenticeId, a.startDate
      """)
  List<Assignment> findAllOverlapping(
      @Param("statuses") Collection<AssignmentStatus> statuses,
      @Param("from") LocalDate from,
      @Param("to") LocalDate to);
}
