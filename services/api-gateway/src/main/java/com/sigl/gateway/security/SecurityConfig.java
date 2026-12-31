package com.sigl.gateway.security;

import static org.springframework.security.config.Customizer.withDefaults;

import java.util.List;

import org.springframework.beans.factory.annotation.Value;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;
import org.springframework.http.HttpMethod;
import org.springframework.security.config.annotation.web.reactive.EnableWebFluxSecurity;
import org.springframework.security.config.web.server.ServerHttpSecurity;
import org.springframework.security.oauth2.core.DelegatingOAuth2TokenValidator;
import org.springframework.security.oauth2.jwt.JwtException;
import org.springframework.security.oauth2.jwt.JwtValidators;
import org.springframework.security.oauth2.jwt.NimbusReactiveJwtDecoder;
import org.springframework.security.oauth2.jwt.ReactiveJwtDecoder;
import org.springframework.security.oauth2.server.resource.authentication.JwtAuthenticationConverter;
import org.springframework.security.oauth2.server.resource.authentication.ReactiveJwtAuthenticationConverterAdapter;
import org.springframework.security.web.server.SecurityWebFilterChain;
import org.springframework.security.web.server.authentication.ServerAuthenticationEntryPointFailureHandler;
import org.springframework.web.cors.CorsConfiguration;
import org.springframework.web.cors.reactive.CorsConfigurationSource;
import org.springframework.web.cors.reactive.UrlBasedCorsConfigurationSource;

/**
 * Entry checks of the platform: every {@code /api/**} call needs a valid Keycloak access token.
 *
 * <p>The gateway enforces only the coarse rule R7 (the SCHOOL role never reaches project
 * content). Finer role and object-level rights stay in each service, according to the
 * access rights matrix (Part 2 §6), even for a request accepted here.
 */
@Configuration
@EnableWebFluxSecurity
public class SecurityConfig {

    /** Services holding project content, closed to the SCHOOL role (rule R7). */
    static final String[] PROJECT_CONTENT_PATHS = {
            "/api/projets/**", "/api/ressources/**", "/api/reunions/**", "/api/documents/**"};

    /**
     * Every role except SCHOOL. Roles can be combined, so a school contact who also holds
     * one of these roles keeps the access that role gives.
     */
    static final String[] ROLES_WITH_PROJECT_ACCESS = {
            "ADMIN", "HR", "MANAGEMENT", "PROJECT_MANAGER", "APPRENTICE", "MASTER", "COLLABORATOR"};

    /**
     * Swagger UI and the OpenAPI documents of the services (T05). Public when turned on. When
     * turned off, {@code ApiDocsDisabledFilter} answers 404 before this chain, and this chain
     * still denies them in case a request gets past the filter.
     */
    public static final String[] API_DOCS_PATHS = {
            "/swagger-ui.html", "/swagger-ui/**", "/webjars/swagger-ui/**", "/v3/api-docs/**"};

    @Bean
    SecurityWebFilterChain securityWebFilterChain(
            ServerHttpSecurity http, @Value("${sigl.api-docs.enabled:false}") boolean apiDocsEnabled) {
        JwtAuthenticationConverter jwtConverter = new JwtAuthenticationConverter();
        jwtConverter.setJwtGrantedAuthoritiesConverter(new RealmRolesConverter());

        KeycloakAwareEntryPoint entryPoint = new KeycloakAwareEntryPoint();
        ServerAuthenticationEntryPointFailureHandler failureHandler =
                new ServerAuthenticationEntryPointFailureHandler(entryPoint);
        // By default a Keycloak outage is rethrown and ends as a 500; hand it to the entry point (503).
        failureHandler.setRethrowAuthenticationServiceException(false);

        return http
                // Stateless bearer-token API: no session cookie, so no CSRF token to protect.
                .csrf(ServerHttpSecurity.CsrfSpec::disable)
                .cors(withDefaults())
                .authorizeExchange(exchanges -> {
                    exchanges
                            .pathMatchers(HttpMethod.OPTIONS, "/**").permitAll()
                            .pathMatchers("/actuator/health", "/actuator/health/**").permitAll()
                            .pathMatchers(HttpMethod.GET, "/api/supervision").hasRole("ADMIN");
                    // Turned off, the documentation paths fall to the final denyAll.
                    if (apiDocsEnabled) {
                        exchanges.pathMatchers(API_DOCS_PATHS).permitAll();
                    }
                    exchanges
                            // Service-to-service routes (Part 2 §4) are never exposed to the client.
                            .pathMatchers("/internal/**").denyAll()
                            .pathMatchers(PROJECT_CONTENT_PATHS).hasAnyRole(ROLES_WITH_PROJECT_ACCESS)
                            .pathMatchers("/api/**").authenticated()
                            .anyExchange().denyAll();
                })
                .oauth2ResourceServer(resourceServer -> resourceServer
                        .jwt(jwt -> jwt.jwtAuthenticationConverter(
                                new ReactiveJwtAuthenticationConverterAdapter(jwtConverter)))
                        .authenticationEntryPoint(entryPoint)
                        .authenticationFailureHandler(failureHandler))
                .build();
    }

    /**
     * Built from the JWK set URI rather than the issuer URI, so that the gateway starts
     * even when Keycloak is not up yet; keys are fetched on the first request.
     */
    @Bean
    ReactiveJwtDecoder jwtDecoder(GatewaySecurityProperties properties) {
        NimbusReactiveJwtDecoder decoder = NimbusReactiveJwtDecoder
                .withJwkSetUri(properties.jwkSetUri())
                .build();
        decoder.setJwtValidator(new DelegatingOAuth2TokenValidator<>(
                JwtValidators.createDefaultWithIssuer(properties.issuerUri()),
                new AudienceValidator(properties.audience())));
        // When Keycloak is unreachable the decoder fails with an IllegalStateException that
        // escapes Spring Security (500). As a JwtException that is not a BadJwtException, it
        // becomes an AuthenticationServiceException, answered 503 by KeycloakAwareEntryPoint.
        return token -> decoder.decode(token).onErrorMap(
                error -> !(error instanceof JwtException),
                error -> new JwtException("Cannot fetch the Keycloak realm keys", error));
    }

    @Bean
    CorsConfigurationSource corsConfigurationSource(GatewaySecurityProperties properties) {
        CorsConfiguration configuration = new CorsConfiguration();
        configuration.setAllowedOrigins(properties.allowedOrigins());
        configuration.setAllowedMethods(List.of("GET", "POST", "PUT", "PATCH", "DELETE", "OPTIONS"));
        // Any request header: origins are whitelisted and no credentials (cookies) are allowed.
        configuration.setAllowedHeaders(List.of(CorsConfiguration.ALL));
        configuration.setExposedHeaders(List.of("Location", "Content-Disposition"));
        configuration.setMaxAge(3600L);

        UrlBasedCorsConfigurationSource source = new UrlBasedCorsConfigurationSource();
        source.registerCorsConfiguration("/api/**", configuration);
        return source;
    }
}
