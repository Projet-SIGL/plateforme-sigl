package com.sigl.apprentis.api;

import io.swagger.v3.oas.annotations.OpenAPIDefinition;
import io.swagger.v3.oas.annotations.enums.SecuritySchemeType;
import io.swagger.v3.oas.annotations.info.Info;
import io.swagger.v3.oas.annotations.security.SecurityRequirement;
import io.swagger.v3.oas.annotations.security.SecurityScheme;
import org.springframework.context.annotation.Configuration;

/**
 * Every business route needs a Keycloak access token: declaring it lets Swagger UI send one
 * ("Authorize" button) and tells the reader of the document that the token is required.
 */
@Configuration
@OpenAPIDefinition(
    info = @Info(title = "apprentis", version = "v1"),
    security = @SecurityRequirement(name = OpenApiConfig.BEARER_JWT))
@SecurityScheme(
    name = OpenApiConfig.BEARER_JWT,
    type = SecuritySchemeType.HTTP,
    scheme = "bearer",
    bearerFormat = "JWT")
public class OpenApiConfig {

  static final String BEARER_JWT = "bearer-jwt";
}
