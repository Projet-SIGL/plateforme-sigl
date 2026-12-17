package com.sigl.projets.infrastructure;

import com.sigl.projets.domain.Project;
import java.util.UUID;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.JpaSpecificationExecutor;

public interface ProjectRepository
    extends JpaRepository<Project, UUID>, JpaSpecificationExecutor<Project> {

  boolean existsByNameIgnoreCase(String name);
}
