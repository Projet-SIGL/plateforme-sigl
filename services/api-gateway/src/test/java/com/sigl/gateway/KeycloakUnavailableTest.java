package com.sigl.gateway;

import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.boot.test.context.SpringBootTest.WebEnvironment;
import org.springframework.http.HttpHeaders;
import org.springframework.test.context.DynamicPropertyRegistry;
import org.springframework.test.context.DynamicPropertySource;
import org.springframework.test.web.reactive.server.WebTestClient;

/**
 * Keycloak down: the realm keys cannot be fetched, so no token can be checked.
 */
@SpringBootTest(webEnvironment = WebEnvironment.RANDOM_PORT)
class KeycloakUnavailableTest {

    @Autowired
    private WebTestClient client;

    @DynamicPropertySource
    static void gatewayProperties(DynamicPropertyRegistry registry) {
        registry.add("sigl.security.issuer-uri", () -> TestTokens.ISSUER);
        // Port 1 is never listening: the connection is refused at once.
        registry.add("sigl.security.jwk-set-uri", () -> "http://localhost:1/protocol/openid-connect/certs");
    }

    @Test
    void answersServiceUnavailableRatherThanUnauthorized() {
        client.get().uri("/api/projets")
                .header(HttpHeaders.AUTHORIZATION, "Bearer " + new TestTokens().validToken())
                .exchange()
                .expectStatus().isEqualTo(503)
                .expectHeader().doesNotExist(HttpHeaders.WWW_AUTHENTICATE);
    }
}
