package com.sigl.gateway.supervision;

import java.time.Duration;
import java.time.Instant;
import java.util.LinkedHashMap;
import java.util.Map;

import com.fasterxml.jackson.databind.JsonNode;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.stereotype.Service;
import org.springframework.web.reactive.function.client.WebClient;
import reactor.core.publisher.Flux;
import reactor.core.publisher.Mono;

/** Reads the private actuator endpoints and reports an outage without failing the dashboard. */
@Service
public class HealthDashboardService {

    private final WebClient webClient;
    private final Map<String, String> serviceUrls;

    public HealthDashboardService(
            WebClient.Builder webClientBuilder,
            @Value("${APPRENTIS_SERVICE_URL:http://localhost:8081}") String apprentisUrl,
            @Value("${PROJETS_SERVICE_URL:http://localhost:8082}") String projetsUrl,
            @Value("${RESSOURCES_SERVICE_URL:http://localhost:8083}") String ressourcesUrl,
            @Value("${REUNIONS_DOCUMENTS_SERVICE_URL:http://localhost:8084}") String reunionsDocumentsUrl,
            @Value("${APPRECIATIONS_SERVICE_URL:http://localhost:8085}") String appreciationsUrl,
            @Value("${NOTIFICATIONS_SERVICE_URL:http://localhost:8086}") String notificationsUrl) {
        this.webClient = webClientBuilder.build();
        Map<String, String> urls = new LinkedHashMap<>();
        urls.put("apprentis", apprentisUrl);
        urls.put("projets", projetsUrl);
        urls.put("ressources", ressourcesUrl);
        urls.put("reunions-documents", reunionsDocumentsUrl);
        urls.put("appreciations", appreciationsUrl);
        urls.put("notifications", notificationsUrl);
        this.serviceUrls = urls;
    }

    public Flux<ServiceHealth> getHealth() {
        return Flux.fromIterable(serviceUrls.entrySet())
                .flatMapSequential(entry -> check(entry.getKey(), entry.getValue()));
    }

    private Mono<ServiceHealth> check(String service, String baseUrl) {
        return webClient.get()
                .uri(trimTrailingSlash(baseUrl) + "/actuator/health")
                .retrieve()
                .bodyToMono(JsonNode.class)
                .timeout(Duration.ofSeconds(3))
                .map(body -> result(service, body.path("status").asText(), Instant.now()))
                .defaultIfEmpty(result(service, "DOWN", Instant.now()))
                .onErrorResume(error -> Mono.just(result(service, "DOWN", Instant.now())));
    }

    private ServiceHealth result(String service, String observedStatus, Instant checkedAt) {
        return new ServiceHealth(service, "UP".equals(observedStatus) ? "UP" : "DOWN", checkedAt);
    }

    private String trimTrailingSlash(String url) {
        return url.endsWith("/") ? url.substring(0, url.length() - 1) : url;
    }
}
