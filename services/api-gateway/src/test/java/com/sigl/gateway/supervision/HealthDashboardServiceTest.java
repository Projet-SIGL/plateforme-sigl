package com.sigl.gateway.supervision;

import static org.assertj.core.api.Assertions.assertThat;

import java.io.IOException;
import java.util.concurrent.TimeUnit;

import okhttp3.mockwebserver.MockResponse;
import okhttp3.mockwebserver.MockWebServer;
import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.springframework.web.reactive.function.client.WebClient;
import reactor.test.StepVerifier;

class HealthDashboardServiceTest {

    private final MockWebServer healthyService = new MockWebServer();
    private final MockWebServer unhealthyService = new MockWebServer();

    @BeforeEach
    void startServers() throws IOException {
        healthyService.start();
        unhealthyService.start();
    }

    @AfterEach
    void stopServers() throws IOException {
        healthyService.shutdown();
        unhealthyService.shutdown();
    }

    @Test
    void reportsDownWhenHealthEndpointReturnsAnEmptyBody() throws IOException {
        MockWebServer emptyService = new MockWebServer();
        emptyService.start();
        try {
            emptyService.enqueue(new MockResponse().setResponseCode(200));
            HealthDashboardService service = new HealthDashboardService(
                    WebClient.builder(), emptyService.url("/").toString(), healthyService.url("/").toString(),
                    healthyService.url("/").toString(), healthyService.url("/").toString(),
                    healthyService.url("/").toString(), healthyService.url("/").toString());

            StepVerifier.create(service.getHealth().collectList())
                    .assertNext(results -> assertThat(results)
                            .filteredOn(result -> result.service().equals("apprentis"))
                            .singleElement().extracting(ServiceHealth::status).isEqualTo("DOWN"))
                    .verifyComplete();
        } finally {
            emptyService.shutdown();
        }
    }

    @Test
    void returnsEachServiceStatusAndTimestampIndependently() throws InterruptedException {
        for (int i = 0; i < 5; i++) {
            healthyService.enqueue(new MockResponse().setHeader("Content-Type", "application/json")
                    .setBody("{\"status\":\"UP\"}"));
        }
        unhealthyService.enqueue(new MockResponse().setResponseCode(503));
        HealthDashboardService service = new HealthDashboardService(
                WebClient.builder(), healthyService.url("/").toString(), unhealthyService.url("/").toString(),
                healthyService.url("/").toString(), healthyService.url("/").toString(),
                healthyService.url("/").toString(), healthyService.url("/").toString());

        StepVerifier.create(service.getHealth().collectList())
                .assertNext(results -> {
                    assertThat(results).extracting(ServiceHealth::service)
                            .containsExactly("apprentis", "projets", "ressources", "reunions-documents",
                                    "appreciations", "notifications");
                    assertThat(results).filteredOn(result -> result.service().equals("apprentis"))
                            .singleElement().satisfies(result -> {
                                assertThat(result.status()).isEqualTo("UP");
                                assertThat(result.checkedAt()).isNotNull();
                            });
                    assertThat(results).filteredOn(result -> result.service().equals("projets"))
                            .singleElement().extracting(ServiceHealth::status).isEqualTo("DOWN");
                })
                .verifyComplete();
        assertThat(healthyService.takeRequest(1, TimeUnit.SECONDS).getPath()).isEqualTo("/actuator/health");
        assertThat(unhealthyService.takeRequest(1, TimeUnit.SECONDS).getPath()).isEqualTo("/actuator/health");
    }
}
