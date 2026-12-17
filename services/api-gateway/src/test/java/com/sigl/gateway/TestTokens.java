package com.sigl.gateway;

import java.time.Instant;
import java.util.Date;
import java.util.List;
import java.util.Map;
import java.util.UUID;

import com.nimbusds.jose.JOSEException;
import com.nimbusds.jose.JWSAlgorithm;
import com.nimbusds.jose.JWSHeader;
import com.nimbusds.jose.crypto.RSASSASigner;
import com.nimbusds.jose.jwk.JWKSet;
import com.nimbusds.jose.jwk.RSAKey;
import com.nimbusds.jose.jwk.gen.RSAKeyGenerator;
import com.nimbusds.jwt.JWTClaimsSet;
import com.nimbusds.jwt.SignedJWT;

/**
 * Signs access tokens shaped like Keycloak's, with a key pair generated for the test run.
 */
public final class TestTokens {

    public static final String ISSUER = "http://issuer.test/realms/sigl";
    public static final String AUDIENCE = "sigl-api";

    private final RSAKey signingKey;

    public TestTokens() {
        try {
            signingKey = new RSAKeyGenerator(2048).keyID(UUID.randomUUID().toString()).generate();
        } catch (JOSEException e) {
            throw new IllegalStateException("Cannot generate the test signing key", e);
        }
    }

    /** Public half of the key, in the JSON format Keycloak serves at {@code /protocol/openid-connect/certs}. */
    public String jwkSetJson() {
        return new JWKSet(signingKey.toPublicJWK()).toString();
    }

    public String validToken() {
        return tokenWithRoles(List.of("APPRENTICE"));
    }

    public String tokenWithRoles(List<String> realmRoles) {
        return token(ISSUER, List.of(AUDIENCE, "account"), Instant.now().plusSeconds(300), realmRoles);
    }

    public String token(String issuer, List<String> audience, Instant expiresAt) {
        return token(issuer, audience, expiresAt, List.of("APPRENTICE"));
    }

    private String token(String issuer, List<String> audience, Instant expiresAt, List<String> realmRoles) {
        JWTClaimsSet claims = new JWTClaimsSet.Builder()
                .issuer(issuer)
                .subject(UUID.randomUUID().toString())
                .audience(audience)
                .issueTime(Date.from(expiresAt.minusSeconds(300)))
                .expirationTime(Date.from(expiresAt))
                .claim("realm_access", Map.of("roles", realmRoles))
                .build();
        try {
            SignedJWT jwt = new SignedJWT(
                    new JWSHeader.Builder(JWSAlgorithm.RS256).keyID(signingKey.getKeyID()).build(),
                    claims);
            jwt.sign(new RSASSASigner(signingKey));
            return jwt.serialize();
        } catch (JOSEException e) {
            throw new IllegalStateException("Cannot sign the test token", e);
        }
    }
}
