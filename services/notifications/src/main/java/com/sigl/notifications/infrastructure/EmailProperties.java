package com.sigl.notifications.infrastructure;

import jakarta.validation.constraints.NotBlank;
import org.springframework.boot.context.properties.ConfigurationProperties;
import org.springframework.validation.annotation.Validated;

/**
 * @param from sender address
 * @param frontendUrl public address of the client, put in front of the links
 */
@Validated
@ConfigurationProperties(prefix = "sigl.email")
record EmailProperties(@NotBlank String from, @NotBlank String frontendUrl) {}
