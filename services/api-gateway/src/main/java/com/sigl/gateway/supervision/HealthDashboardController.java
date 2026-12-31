package com.sigl.gateway.supervision;

import java.util.List;

import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.RestController;
import reactor.core.publisher.Mono;

/** Admin-only system health endpoint; actuator endpoints remain private to the gateway network. */
@RestController
public class HealthDashboardController {

    private final HealthDashboardService healthDashboardService;

    public HealthDashboardController(HealthDashboardService healthDashboardService) {
        this.healthDashboardService = healthDashboardService;
    }

    @GetMapping("/api/supervision")
    public Mono<List<ServiceHealth>> getHealth() {
        return healthDashboardService.getHealth().collectList();
    }
}
