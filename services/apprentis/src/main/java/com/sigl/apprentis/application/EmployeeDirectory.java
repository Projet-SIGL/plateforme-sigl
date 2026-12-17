package com.sigl.apprentis.application;

import com.sigl.apprentis.domain.EmployeeName;
import java.util.Optional;
import java.util.Set;
import java.util.UUID;

/**
 * Where employee names are read. Backed by Keycloak until the Employee table of this service
 * replicates them (class dictionary, Part 1 §2); the endpoint contract does not depend on it.
 */
public interface EmployeeDirectory {

  /** Empty when no account has this id. */
  Optional<EmployeeName> findByUserId(UUID userId);

  /** Realm roles of the account, composite ones included; empty when no account has this id. */
  Optional<Set<String>> realmRolesOf(UUID userId);
}
