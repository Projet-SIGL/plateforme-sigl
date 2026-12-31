package com.sigl.notifications.messaging;

import jakarta.validation.constraints.NotBlank;
import org.springframework.boot.context.properties.ConfigurationProperties;
import org.springframework.validation.annotation.Validated;

/** Names of the broker objects this service uses, set in {@code application.yml}. */
@Validated
@ConfigurationProperties(prefix = "sigl.messaging")
public record MessagingProperties(
    @NotBlank String exchange, @NotBlank String queue, @NotBlank String deadLetterQueue) {}
