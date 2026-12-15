package com.sigl.gateway;

import static org.assertj.core.api.Assertions.assertThat;

import java.io.IOException;

import okhttp3.mockwebserver.MockResponse;
import okhttp3.mockwebserver.MockWebServer;
import org.junit.jupiter.api.AfterAll;
import org.junit.jupiter.api.BeforeAll;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.boot.test.context.SpringBootTest.WebEnvironment;
import org.springframework.test.context.DynamicPropertyRegistry;
import org.springframework.test.context.DynamicPropertySource;
import org.springframework.test.web.reactive.server.WebTestClient;

/**
 * Default setting, used in production ({@code SPRINGDOC_ENABLED} not set): no Swagger UI and no
 * service document. The paths answer 404, not 401: no token would open them.
 */
@SpringBootTest(webEnvironment = WebEnvironment.RANDOM_PORT)
class ApiDocsDisabledTest {

    private static final MockWebServer PROJETS = new MockWebServer();

    @Autowired
    private WebTestClient client;

    @BeforeAll
    static void startFakeService() throws IOException {
        PROJETS.enqueue(new MockResponse().setBody("{}"));
        PROJETS.start();
    }

    @AfterAll
    static void stopFakeService() throws IOException {
        PROJETS.shutdown();
    }

    @DynamicPropertySource
    static void gatewayProperties(DynamicPropertyRegistry registry) {
        registry.add("sigl.security.issuer-uri", () -> TestTokens.ISSUER);
        registry.add("PROJETS_SERVICE_URL", () -> "http://localhost:" + PROJETS.getPort());
    }

    @Test
    void doesNotServeTheSwaggerUi() {
        client.get().uri("/swagger-ui.html").exchange()
                .expectStatus().isNotFound();
        client.get().uri("/webjars/swagger-ui/index.html").exchange()
                .expectStatus().isNotFound();
        client.get().uri("/v3/api-docs/gateway/swagger-config").exchange()
                .expectStatus().isNotFound();
    }

    @Test
    void doesNotForwardTheOpenApiDocumentOfAService() {
        client.get().uri("/v3/api-docs/projets").exchange()
                .expectStatus().isNotFound();

        assertThat(PROJETS.getRequestCount()).isZero();
    }
}
