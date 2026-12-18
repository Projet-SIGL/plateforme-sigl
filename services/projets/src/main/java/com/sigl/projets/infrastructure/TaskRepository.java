package com.sigl.projets.infrastructure;

import com.sigl.projets.domain.Task;
import java.util.List;
import java.util.Optional;
import java.util.UUID;
import org.springframework.data.jpa.repository.JpaRepository;

public interface TaskRepository extends JpaRepository<Task, UUID> {

  List<Task> findByProjectIdOrderByTitle(UUID projectId);

  List<Task> findByAssigneeIdOrderByTitle(UUID assigneeId);

  Optional<Task> findByIdAndProjectId(UUID id, UUID projectId);
}
