package com.sigl.apprentis.application;

import com.sigl.apprentis.domain.AlreadyExistsException;
import com.sigl.apprentis.domain.InvalidRequestException;
import com.sigl.apprentis.domain.School;
import com.sigl.apprentis.infrastructure.SchoolRepository;
import java.util.List;
import org.springframework.dao.DataIntegrityViolationException;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

/** Registers schools and finds them again, so that HR selects a school instead of recreating it (R02). */
@Service
public class SchoolService {

  private final SchoolRepository schools;

  public SchoolService(SchoolRepository schools) {
    this.schools = schools;
  }

  @Transactional
  public School create(String name, String address) {
    String cleanName = name == null ? "" : name.strip();
    String cleanAddress = address == null ? "" : address.strip();
    if (cleanName.isEmpty() || cleanAddress.isEmpty()) {
      throw new InvalidRequestException("A school needs a name and an address");
    }
    if (schools.existsBySameName(cleanName)) {
      throw new AlreadyExistsException("A school named '" + cleanName + "' already exists");
    }
    try {
      return schools.saveAndFlush(new School(cleanName, cleanAddress));
    } catch (DataIntegrityViolationException e) {
      // Another request created the same school between the check and the insert.
      throw new AlreadyExistsException("A school named '" + cleanName + "' already exists");
    }
  }

  @Transactional(readOnly = true)
  public List<School> search(String text) {
    return schools.findByNameContainingIgnoreCaseOrderByNameAsc(text == null ? "" : text.strip());
  }
}
