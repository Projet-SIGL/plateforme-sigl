package com.sigl.gateway;

import static org.assertj.core.api.Assertions.assertThat;

import java.io.IOException;
import java.time.Instant;
import java.util.List;
import java.util.Map;
import java.util.concurrent.TimeUnit;
import java.util.stream.Stream;

import okhttp3.mockwebserver.Dispatcher;
import okhttp3.mockwebserver.MockResponse;
import okhttp3.mockwebserver.MockWebServer;
import okhttp3.mockwebserver.RecordedRequest;
import org.junit.jupiter.api.AfterAll;
import org.junit.jupiter.api.BeforeAll;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.CsvSource;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.boot.test.context.SpringBootTest.WebEnvironment;
import org.springframework.http.HttpHeaders;
import org.springframework.http.HttpMethod;
import org.springframework.test.context.DynamicPropertyRegistry;
import org.springframework.test.context.DynamicPropertySource;
import org.springframework.test.web.reactive.server.WebTestClient;

/**
 * Runs the whole gateway against a fake JWK endpoint and one fake server per microservice.
 */
@SpringBootTest(webEnvironment = WebEnvironment.RANDOM_PORT, properties = "sigl.api-docs.enabled=true")
class GatewaySecurityTest {

    private static final String FRONTEND_ORIGIN = "http://localhost:5173";

    private static final String OPENAPI_DOCUMENT = "{\"openapi\":\"3.0.1\",\"paths\":{}}";

    /**
     * Roles Keycloak adds to every account through the {@code default-roles-sigl} composite,
     * so real tokens carry them next to the business role.
     */
    private static final List<String> KEYCLOAK_DEFAULT_ROLES =
            List.of("default-roles-sigl", "offline_access", "uma_authorization");

    private static final TestTokens TOKENS = new TestTokens();
    private static final MockWebServer KEYCLOAK = new MockWebServer();
    private static final Map<String, MockWebServer> SERVICES = Map.of(
            "APPRENTIS", new MockWebServer(),
            "PROJETS", new MockWebServer(),
            "RESSOURCES", new MockWebServer(),
            "REUNIONS_DOCUMENTS", new MockWebServer(),
            "APPRECIATIONS", new MockWebServer(),
            "NOTIFICATIONS", new MockWebServer());

    @Autowired
    private WebTestClient client;

    @BeforeAll
    static void startFakeServers() throws IOException {
        KEYCLOAK.setDispatcher(new Dispatcher() {
            @Override
            public MockResponse dispatch(RecordedRequest request) {
                return new MockResponse()
                        .setHeader(HttpHeaders.CONTENT_TYPE, "application/json")
                        .setBody(TOKENS.jwkSetJson());
            }
        });
        KEYCLOAK.start();
        for (MockWebServer service : SERVICES.values()) {
            service.setDispatcher(new Dispatcher() {
                @Override
                public MockResponse dispatch(RecordedRequest request) {
                    if ("/v3/api-docs".equals(request.getPath())) {
                        return new MockResponse()
                                .setHeader(HttpHeaders.CONTENT_TYPE, "application/json")
                                .setBody(OPENAPI_DOCUMENT);
                    }
                    return new MockResponse().setResponseCode(200).setBody("ok");
                }
            });
            service.start();
        }
    }

    @AfterAll
    static void stopFakeServers() throws IOException {
        KEYCLOAK.shutdown();
        for (MockWebServer service : SERVICES.values()) {
            service.shutdown();
        }
    }

    @DynamicPropertySource
    static void gatewayProperties(DynamicPropertyRegistry registry) {
        registry.add("sigl.security.issuer-uri", () -> TestTokens.ISSUER);
        registry.add("sigl.security.jwk-set-uri", () -> KEYCLOAK.url("/protocol/openid-connect/certs").toString());
        registry.add("sigl.security.allowed-origins", () -> FRONTEND_ORIGIN);
        SERVICES.forEach((name, server) ->
                registry.add(name + "_SERVICE_URL", () -> "http://localhost:" + server.getPort()));
    }

    @Test
    void allowsOnlyAdminToAccessHealthDashboard() {
        client.get().uri("/api/supervision")
                .header(HttpHeaders.AUTHORIZATION, "Bearer " + TOKENS.tokenWithRoles(List.of("ADMIN")))
                .exchange()
                .expectStatus().isOk();
    }

    @Test
    void refusesNonAdminFromHealthDashboard() {
        int forwardedBefore = SERVICES.values().stream().mapToInt(MockWebServer::getRequestCount).sum();

        client.get().uri("/api/supervision")
                .header(HttpHeaders.AUTHORIZATION, "Bearer " + TOKENS.tokenWithRoles(List.of("HR")))
                .exchange()
                .expectStatus().isForbidden();

        assertThat(SERVICES.values().stream().mapToInt(MockWebServer::getRequestCount).sum())
                .isEqualTo(forwardedBefore);
    }

    @Test
    void rejectsRequestWithoutToken() {
        int forwardedBefore = SERVICES.get("PROJETS").getRequestCount();

        client.get().uri("/api/projets").exchange()
                .expectStatus().isUnauthorized();

        assertThat(SERVICES.get("PROJETS").getRequestCount()).isEqualTo(forwardedBefore);
    }

    @ParameterizedTest(name = "{0} goes to {1}")
    @CsvSource({
            "/api/apprentis/42/calendrier, APPRENTIS",
            "/api/ecoles, APPRENTIS",
            "/api/employes/7, APPRENTIS",
            "/api/projets/12, PROJETS",
            "/api/ressources/projets/12/architecture, RESSOURCES",
            "/api/reunions, REUNIONS_DOCUMENTS",
            "/api/documents/3, REUNIONS_DOCUMENTS",
            "/api/appreciations, APPRECIATIONS",
            "/api/grilles/1, APPRECIATIONS",
            "/api/syntheses/5, APPRECIATIONS",
            "/api/notifications, NOTIFICATIONS"
    })
    void routesValidRequestToItsServiceWithTheToken(String path, String service) throws InterruptedException {
        // Other tests that get a 200 leave their forwarded request in the same fake server.
        discardRecordedRequests(SERVICES.get(service));
        String token = TOKENS.validToken();

        client.get().uri(path)
                .header(HttpHeaders.AUTHORIZATION, "Bearer " + token)
                .exchange()
                .expectStatus().isOk();

        RecordedRequest forwarded = SERVICES.get(service).takeRequest(5, TimeUnit.SECONDS);
        assertThat(forwarded).isNotNull();
        assertThat(forwarded.getPath()).isEqualTo(path);
        // Each service checks the token again against the access rights matrix.
        assertThat(forwarded.getHeader(HttpHeaders.AUTHORIZATION)).isEqualTo("Bearer " + token);
    }

    @Test
    void rejectsTokenForAnotherAudience() {
        String token = TOKENS.token(TestTokens.ISSUER, List.of("account"), Instant.now().plusSeconds(300));

        client.get().uri("/api/projets")
                .header(HttpHeaders.AUTHORIZATION, "Bearer " + token)
                .exchange()
                .expectStatus().isUnauthorized();
    }

    @Test
    void rejectsTokenFromAnotherIssuer() {
        String token = TOKENS.token("http://other.test/realms/sigl", List.of("sigl-api"), Instant.now().plusSeconds(300));

        client.get().uri("/api/projets")
                .header(HttpHeaders.AUTHORIZATION, "Bearer " + token)
                .exchange()
                .expectStatus().isUnauthorized();
    }

    @Test
    void rejectsExpiredToken() {
        // Beyond the default 60-second clock skew tolerance.
        String token = TOKENS.token(TestTokens.ISSUER, List.of("sigl-api"), Instant.now().minusSeconds(120));

        client.get().uri("/api/projets")
                .header(HttpHeaders.AUTHORIZATION, "Bearer " + token)
                .exchange()
                .expectStatus().isUnauthorized();
    }

    @Test
    void rejectsTokenSignedWithAnotherKey() {
        String token = new TestTokens().validToken();

        client.get().uri("/api/projets")
                .header(HttpHeaders.AUTHORIZATION, "Bearer " + token)
                .exchange()
                .expectStatus().isUnauthorized();
    }

    @Test
    void rejectsMalformedBearerValue() {
        client.get().uri("/api/projets")
                .header(HttpHeaders.AUTHORIZATION, "Bearer not-a-jwt")
                .exchange()
                .expectStatus().isUnauthorized()
                .expectHeader().valueMatches(HttpHeaders.WWW_AUTHENTICATE, "Bearer.*");
    }

    @ParameterizedTest(name = "SCHOOL only is refused on {0} (R7)")
    @CsvSource({
            "/api/projets/12",
            "/api/ressources/projets/12/architecture",
            "/api/reunions",
            "/api/documents/3"
    })
    void refusesProjectContentToSchoolRole(String path) {
        client.get().uri(path)
                .header(HttpHeaders.AUTHORIZATION, "Bearer " + TOKENS.tokenWithRoles(List.of("SCHOOL")))
                .exchange()
                .expectStatus().isForbidden();
    }

    @ParameterizedTest(name = "SCHOOL with the Keycloak default roles is refused on {0} (R7)")
    @CsvSource({
            "/api/projets/12",
            "/api/ressources/projets/12/architecture",
            "/api/reunions",
            "/api/documents/3"
    })
    void refusesProjectContentToSchoolRoleWithKeycloakDefaultRoles(String path) {
        client.get().uri(path)
                .header(HttpHeaders.AUTHORIZATION, "Bearer " + TOKENS.tokenWithRoles(withDefaultRoles("SCHOOL")))
                .exchange()
                .expectStatus().isForbidden();
    }

    @ParameterizedTest(name = "Keycloak default roles alone are refused on {0}")
    @CsvSource({
            "/api/projets/12",
            "/api/ressources/projets/12/architecture",
            "/api/reunions",
            "/api/documents/3"
    })
    void refusesProjectContentToKeycloakDefaultRolesOnly(String path) {
        client.get().uri(path)
                .header(HttpHeaders.AUTHORIZATION, "Bearer " + TOKENS.tokenWithRoles(KEYCLOAK_DEFAULT_ROLES))
                .exchange()
                .expectStatus().isForbidden();
    }

    @Test
    void keepsProjectAccessForBusinessRoleWithKeycloakDefaultRoles() {
        client.get().uri("/api/projets/12")
                .header(HttpHeaders.AUTHORIZATION, "Bearer " + TOKENS.tokenWithRoles(withDefaultRoles("APPRENTICE")))
                .exchange()
                .expectStatus().isOk();
    }

    @Test
    void letsSchoolRoleWithKeycloakDefaultRolesReachTheApprenticeCalendar() {
        client.get().uri("/api/apprentis/42/calendrier")
                .header(HttpHeaders.AUTHORIZATION, "Bearer " + TOKENS.tokenWithRoles(withDefaultRoles("SCHOOL")))
                .exchange()
                .expectStatus().isOk();
    }

    @Test
    void keepsProjectAccessForSchoolContactWithAnotherRoleAndKeycloakDefaultRoles() {
        client.get().uri("/api/projets/12")
                .header(HttpHeaders.AUTHORIZATION,
                        "Bearer " + TOKENS.tokenWithRoles(withDefaultRoles("SCHOOL", "COLLABORATOR")))
                .exchange()
                .expectStatus().isOk();
    }

    @Test
    void letsSchoolRoleReachTheApprenticeCalendar() {
        client.get().uri("/api/apprentis/42/calendrier")
                .header(HttpHeaders.AUTHORIZATION, "Bearer " + TOKENS.tokenWithRoles(List.of("SCHOOL")))
                .exchange()
                .expectStatus().isOk();
    }

    @Test
    void keepsProjectAccessForSchoolContactWithAnotherRole() {
        client.get().uri("/api/projets/12")
                .header(HttpHeaders.AUTHORIZATION,
                        "Bearer " + TOKENS.tokenWithRoles(List.of("SCHOOL", "COLLABORATOR")))
                .exchange()
                .expectStatus().isOk();
    }

    @Test
    void refusesProjectContentToTokenWithoutRoles() {
        client.get().uri("/api/projets/12")
                .header(HttpHeaders.AUTHORIZATION, "Bearer " + TOKENS.tokenWithRoles(List.of()))
                .exchange()
                .expectStatus().isForbidden();
    }

    @Test
    void allowsAnyRequestHeaderInPreflight() {
        client.options().uri("/api/projets")
                .header(HttpHeaders.ORIGIN, FRONTEND_ORIGIN)
                .header(HttpHeaders.ACCESS_CONTROL_REQUEST_METHOD, HttpMethod.PUT.name())
                .header(HttpHeaders.ACCESS_CONTROL_REQUEST_HEADERS, "authorization, x-correlation-id, if-match")
                .exchange()
                .expectStatus().isOk();
    }

    @Test
    void neverExposesInternalRoutes() {
        client.get().uri("/internal/projets/12/membres")
                .header(HttpHeaders.AUTHORIZATION, "Bearer " + TOKENS.validToken())
                .exchange()
                .expectStatus().isForbidden();
    }

    @Test
    void allowsPreflightFromTheReactClient() {
        client.options().uri("/api/projets")
                .header(HttpHeaders.ORIGIN, FRONTEND_ORIGIN)
                .header(HttpHeaders.ACCESS_CONTROL_REQUEST_METHOD, HttpMethod.GET.name())
                .header(HttpHeaders.ACCESS_CONTROL_REQUEST_HEADERS, HttpHeaders.AUTHORIZATION)
                .exchange()
                .expectStatus().isOk()
                .expectHeader().valueEquals(HttpHeaders.ACCESS_CONTROL_ALLOW_ORIGIN, FRONTEND_ORIGIN);
    }

    @Test
    void refusesPreflightFromAnUnknownOrigin() {
        client.options().uri("/api/projets")
                .header(HttpHeaders.ORIGIN, "http://evil.test")
                .header(HttpHeaders.ACCESS_CONTROL_REQUEST_METHOD, HttpMethod.GET.name())
                .exchange()
                .expectStatus().isForbidden();
    }

    @Test
    void exposesHealthWithoutToken() {
        client.get().uri("/actuator/health").exchange()
                .expectStatus().isOk();
    }

    @Test
    void servesTheSwaggerUiWithoutToken() {
        client.get().uri("/swagger-ui.html").exchange()
                .expectStatus().is3xxRedirection();
        client.get().uri("/webjars/swagger-ui/index.html").exchange()
                .expectStatus().isOk();
    }

    @Test
    void listsTheDocumentOfEveryServiceInTheSwaggerUi() {
        client.get().uri("/v3/api-docs/gateway/swagger-config").exchange()
                .expectStatus().isOk()
                .expectBody()
                .jsonPath("$.urls.length()").isEqualTo(6)
                .jsonPath("$.urls[?(@.name == 'projets')].url").isEqualTo("/v3/api-docs/projets");
    }

    @ParameterizedTest(name = "/v3/api-docs/{0} reaches {1}")
    @CsvSource({
            "apprentis, APPRENTIS",
            "projets, PROJETS",
            "ressources, RESSOURCES",
            "reunions-documents, REUNIONS_DOCUMENTS",
            "appreciations, APPRECIATIONS",
            "notifications, NOTIFICATIONS"})
    void routesTheOpenApiDocumentOfEachServiceWithoutToken(String path, String service) {
        int forwardedBefore = SERVICES.get(service).getRequestCount();

        client.get().uri("/v3/api-docs/" + path).exchange()
                .expectStatus().isOk()
                .expectBody().json(OPENAPI_DOCUMENT);

        assertThat(SERVICES.get(service).getRequestCount()).isEqualTo(forwardedBefore + 1);
    }

    private static void discardRecordedRequests(MockWebServer server) throws InterruptedException {
        while (server.takeRequest(0, TimeUnit.MILLISECONDS) != null) {
            // Only empties the queue.
        }
    }

    private static List<String> withDefaultRoles(String... businessRoles) {
        return Stream.concat(Stream.of(businessRoles), KEYCLOAK_DEFAULT_ROLES.stream()).toList();
    }
}
