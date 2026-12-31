package com.sigl.gateway.supervision;

import java.time.Instant;

/** Health state observed for one microservice. */
public record ServiceHealth(String service, String status, Instant checkedAt) {}
