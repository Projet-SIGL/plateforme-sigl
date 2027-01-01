package com.sigl.projets.infrastructure;

import com.sigl.projets.application.UpcomingMilestone;
import com.sigl.projets.domain.Milestone;
import com.sigl.projets.domain.ProjectStatus;
import java.time.LocalDate;
import java.util.Collection;
import java.util.List;
import java.util.UUID;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;

public interface MilestoneRepository extends JpaRepository<Milestone, UUID> {

  /** Milestones not reached yet and due in the period (both bounds included), with their project manager. */
  @Query(
      """
      SELECT new com.sigl.projets.application.UpcomingMilestone(m.id, p.id, p.managerId, m.dueDate)
      FROM Milestone m JOIN Project p ON p.id = m.projectId
      WHERE m.reachedAt IS NULL AND m.dueDate BETWEEN :from AND :to AND p.status NOT IN :ignoredStatuses
      ORDER BY m.dueDate, m.id
      """)
  List<UpcomingMilestone> findUpcoming(
      LocalDate from, LocalDate to, Collection<ProjectStatus> ignoredStatuses);
}
