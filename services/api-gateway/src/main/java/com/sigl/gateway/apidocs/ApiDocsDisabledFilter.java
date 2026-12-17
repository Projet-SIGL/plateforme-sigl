package com.sigl.gateway.apidocs;

import com.sigl.gateway.security.SecurityConfig;

import org.springframework.boot.autoconfigure.condition.ConditionalOnProperty;
import org.springframework.core.Ordered;
import org.springframework.core.annotation.Order;
import org.springframework.http.HttpStatus;
import org.springframework.stereotype.Component;
import org.springframework.util.AntPathMatcher;
import org.springframework.web.server.ServerWebExchange;
import org.springframework.web.server.WebFilter;
import org.springframework.web.server.WebFilterChain;
import reactor.core.publisher.Mono;

/**
 * Documentation turned off (the default, production): every documentation path answers 404
 * before security and routing, so no token opens it and no service document is forwarded.
 * Runs first because the Swagger UI files would otherwise still be served as static webjars.
 */
@Component
@Order(Ordered.HIGHEST_PRECEDENCE)
@ConditionalOnProperty(name = "sigl.api-docs.enabled", havingValue = "false", matchIfMissing = true)
public class ApiDocsDisabledFilter implements WebFilter {

    private static final AntPathMatcher MATCHER = new AntPathMatcher();

    @Override
    public Mono<Void> filter(ServerWebExchange exchange, WebFilterChain chain) {
        String path = exchange.getRequest().getPath().pathWithinApplication().value();
        for (String pattern : SecurityConfig.API_DOCS_PATHS) {
            if (MATCHER.match(pattern, path)) {
                exchange.getResponse().setStatusCode(HttpStatus.NOT_FOUND);
                return exchange.getResponse().setComplete();
            }
        }
        return chain.filter(exchange);
    }
}
