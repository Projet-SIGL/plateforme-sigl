package com.sigl.gateway.security;

import java.util.List;

import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotEmpty;

import org.springframework.boot.context.properties.ConfigurationProperties;
import org.springframework.validation.annotation.Validated;

/**
 * Settings of the token check and of CORS, bound from {@code sigl.security.*}.
 *
 * @param issuerUri      expected {@code iss} claim: the public URL of the Keycloak realm
 * @param jwkSetUri      where the realm public keys are fetched; differs from the issuer
 *                       when the gateway reaches Keycloak through an internal host name
 * @param audience       audience every access token must carry, so that a token issued
 *                       for another client of the realm is refused
 * @param allowedOrigins origins of the React client allowed by CORS
 */
@Validated
@ConfigurationProperties("sigl.security")
public record GatewaySecurityProperties(
        @NotBlank String issuerUri,
        @NotBlank String jwkSetUri,
        @NotBlank String audience,
        @NotEmpty List<String> allowedOrigins) {
}
