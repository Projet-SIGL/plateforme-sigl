package com.sigl.gateway.security;

import static org.assertj.core.api.Assertions.assertThat;

import java.util.List;
import java.util.Map;

import org.junit.jupiter.api.Test;
import org.springframework.security.core.GrantedAuthority;
import org.springframework.security.oauth2.jwt.Jwt;

class RealmRolesConverterTest {

    private final RealmRolesConverter converter = new RealmRolesConverter();

    @Test
    void prefixesEveryRealmRole() {
        Jwt token = tokenWithClaim("realm_access", Map.of("roles", List.of("SCHOOL", "COLLABORATOR")));

        assertThat(converter.convert(token))
                .extracting(GrantedAuthority::getAuthority)
                .containsExactlyInAnyOrder("ROLE_SCHOOL", "ROLE_COLLABORATOR");
    }

    @Test
    void givesNoAuthorityWhenRealmAccessIsMissing() {
        assertThat(converter.convert(tokenWithClaim("scope", "openid"))).isEmpty();
    }

    @Test
    void givesNoAuthorityWhenRolesAreNotAList() {
        assertThat(converter.convert(tokenWithClaim("realm_access", Map.of("roles", "ADMIN")))).isEmpty();
    }

    private static Jwt tokenWithClaim(String name, Object value) {
        return Jwt.withTokenValue("token").header("alg", "RS256").claim(name, value).build();
    }
}
