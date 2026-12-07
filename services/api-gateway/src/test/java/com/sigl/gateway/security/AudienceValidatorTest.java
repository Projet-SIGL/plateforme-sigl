package com.sigl.gateway.security;

import static org.assertj.core.api.Assertions.assertThat;

import java.time.Instant;
import java.util.List;

import org.junit.jupiter.api.Test;
import org.springframework.security.oauth2.jwt.Jwt;

class AudienceValidatorTest {

    private final AudienceValidator validator = new AudienceValidator("sigl-api");

    @Test
    void acceptsTokenWhoseAudienceContainsTheApi() {
        assertThat(validator.validate(tokenWithAudience(List.of("account", "sigl-api"))).hasErrors()).isFalse();
    }

    @Test
    void rejectsTokenIssuedForAnotherAudience() {
        assertThat(validator.validate(tokenWithAudience(List.of("account"))).hasErrors()).isTrue();
    }

    @Test
    void rejectsTokenWithoutAudience() {
        Jwt token = Jwt.withTokenValue("token")
                .header("alg", "RS256")
                .subject("user")
                .issuedAt(Instant.now())
                .build();

        assertThat(validator.validate(token).hasErrors()).isTrue();
    }

    private static Jwt tokenWithAudience(List<String> audience) {
        return Jwt.withTokenValue("token")
                .header("alg", "RS256")
                .subject("user")
                .audience(audience)
                .issuedAt(Instant.now())
                .build();
    }
}
