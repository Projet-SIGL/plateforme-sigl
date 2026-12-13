package com.sigl.projets.infrastructure;

import com.sigl.projets.domain.Milestone;
import java.util.List;
import java.util.UUID;
import org.springframework.data.jpa.repository.JpaRepository;

public interface MilestoneRepository extends JpaRepository<Milestone, UUID> {

  List<Milestone> findByProjectIdOrderByDueDate(UUID projectId);
}
