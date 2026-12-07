package com.sigl.gateway.security;

import org.springframework.http.HttpStatus;
import org.springframework.security.authentication.AuthenticationServiceException;
import org.springframework.security.core.AuthenticationException;
import org.springframework.security.oauth2.server.resource.web.server.BearerTokenServerAuthenticationEntryPoint;
import org.springframework.security.web.server.ServerAuthenticationEntryPoint;
import org.springframework.web.server.ServerWebExchange;

import reactor.core.publisher.Mono;

/**
 * Answers {@code 503} when the token could not be checked because Keycloak is unreachable,
 * and the standard {@code 401} with {@code WWW-Authenticate: Bearer} otherwise.
 *
 * <p>The distinction matters to the React client: a {@code 401} sends the user back to the
 * login page, which cannot help during a Keycloak outage.
 */
public class KeycloakAwareEntryPoint implements ServerAuthenticationEntryPoint {

    private final ServerAuthenticationEntryPoint bearerEntryPoint = new BearerTokenServerAuthenticationEntryPoint();

    @Override
    public Mono<Void> commence(ServerWebExchange exchange, AuthenticationException exception) {
        if (exception instanceof AuthenticationServiceException) {
            return Mono.fromRunnable(() -> exchange.getResponse().setStatusCode(HttpStatus.SERVICE_UNAVAILABLE));
        }
        return bearerEntryPoint.commence(exchange, exception);
    }
}
