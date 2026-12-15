package com.sigl.gateway;

import static org.assertj.core.api.Assertions.assertThat;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.doAnswer;

import java.io.IOException;

import com.sigl.gateway.apidocs.ApiDocsDisabledFilter;
import okhttp3.mockwebserver.MockResponse;
import okhttp3.mockwebserver.MockWebServer;
import org.junit.jupiter.api.AfterAll;
import org.junit.jupiter.api.BeforeAll;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.boot.test.context.SpringBootTest.WebEnvironment;
import org.springframework.test.context.DynamicPropertyRegistry;
import org.springframework.test.context.DynamicPropertySource;
import org.springframework.test.context.bean.override.mockito.MockitoSpyBean;
import org.springframework.test.web.reactive.server.WebTestClient;
import org.springframework.web.server.ServerWebExchange;
import org.springframework.web.server.WebFilterChain;

/**
 * Defence in depth with the documentation turned off (default): if a request got past
 * {@link ApiDocsDisabledFilter}, the security chain still refuses it and nothing is forwarded.
 */
@SpringBootTest(webEnvironment = WebEnvironment.RANDOM_PORT)
class ApiDocsSecurityWhenOffTest {

    private static final MockWebServer PROJETS = new MockWebServer();

    @Autowired
    private WebTestClient client;

    @MockitoSpyBean
    private ApiDocsDisabledFilter apiDocsDisabledFilter;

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

    @BeforeEach
    void letEveryRequestPastTheFilter() {
        doAnswer(call -> call.<WebFilterChain>getArgument(1).filter(call.<ServerWebExchange>getArgument(0)))
                .when(apiDocsDisabledFilter).filter(any(), any());
    }

    @Test
    void refusesTheDocumentOfAServiceWithoutForwardingIt() {
        client.get().uri("/v3/api-docs/projets").exchange()
                .expectStatus().isUnauthorized();

        assertThat(PROJETS.getRequestCount()).isZero();
    }

    @Test
    void refusesTheSwaggerUi() {
        client.get().uri("/webjars/swagger-ui/index.html").exchange()
                .expectStatus().isUnauthorized();
    }
}
