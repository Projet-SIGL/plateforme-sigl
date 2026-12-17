package com.sigl.apprentis.domain;

import java.util.UUID;

/**
 * Display name of an employee, keyed by their Keycloak account id (the JWT {@code sub}).
 * First and last names are null when the account has none, which Keycloak allows.
 */
public record EmployeeName(UUID userId, String firstName, String lastName) {}
