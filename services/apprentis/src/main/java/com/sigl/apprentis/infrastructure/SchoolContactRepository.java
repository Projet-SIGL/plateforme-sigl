package com.sigl.apprentis.infrastructure;

import com.sigl.apprentis.domain.SchoolContact;
import java.util.List;
import java.util.UUID;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;

public interface SchoolContactRepository extends JpaRepository<SchoolContact, UUID> {

  List<SchoolContact> findBySchoolIdOrderByNameAsc(UUID schoolId);

  @Query(value = "SELECT EXISTS (SELECT 1 FROM school WHERE id = :schoolId)", nativeQuery = true)
  boolean schoolExists(UUID schoolId);
}
