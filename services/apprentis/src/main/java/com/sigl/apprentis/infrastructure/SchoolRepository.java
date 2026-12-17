package com.sigl.apprentis.infrastructure;

import com.sigl.apprentis.domain.School;
import java.util.List;
import java.util.Optional;
import java.util.UUID;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;

public interface SchoolRepository extends JpaRepository<School, UUID> {

  @Query("select s from School s where lower(trim(s.name)) = lower(trim(:name))")
  Optional<School> findBySameName(String name);

  List<School> findByNameContainingIgnoreCaseOrderByNameAsc(String name);
}
