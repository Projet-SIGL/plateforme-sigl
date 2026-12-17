package com.sigl.apprentis.api;

import static org.assertj.core.api.Assertions.assertThat;

import com.jayway.jsonpath.DocumentContext;
import com.jayway.jsonpath.JsonPath;
import java.util.Map;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.beans.factory.config.YamlPropertiesFactoryBean;
import org.springframework.boot.autoconfigure.EnableAutoConfiguration;
import org.springframework.boot.autoconfigure.flyway.FlywayAutoConfiguration;
import org.springframework.boot.autoconfigure.jdbc.DataSourceAutoConfiguration;
import org.springframework.boot.autoconfigure.orm.jpa.HibernateJpaAutoConfiguration;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.boot.test.context.SpringBootTest.WebEnvironment;
import org.springframework.boot.test.mock.mockito.MockBean;
import org.springframework.boot.test.web.client.TestRestTemplate;
import org.springframework.context.annotation.Configuration;
import org.springframework.context.annotation.Import;
import org.springframework.core.io.FileSystemResource;
import org.springframework.http.HttpEntity;
import org.springframework.http.HttpHeaders;
import org.springframework.http.HttpMethod;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.security.oauth2.jwt.JwtDecoder;
import org.springframework.test.context.DynamicPropertyRegistry;
import org.springframework.test.context.DynamicPropertySource;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.RestController;

/**
 * Runs a real server: the forwarded headers are applied by a servlet filter that only the
 * embedded server registers. The database is left out, the document does not need it.
 *
 * <p>The test {@code application.yml} hides the main one, so the forwarded-headers setting is
 * read from the main file: removing it there makes the gateway test fail.
 */
@SpringBootTest(
    webEnvironment = WebEnvironment.RANDOM_PORT,
    classes = OpenApiConfigTest.DocumentOnly.class)
class OpenApiConfigTest {

  // Not @SpringBootConfiguration: slice tests of this package (@WebMvcTest) would pick it up
  // as their configuration instead of the application, and lose their controllers.
  @Configuration(proxyBeanMethods = false)
  @EnableAutoConfiguration(
      exclude = {
        DataSourceAutoConfiguration.class,
        HibernateJpaAutoConfiguration.class,
        FlywayAutoConfiguration.class
      })
  @Import({SecurityConfig.class, OpenApiConfig.class, SampleController.class})
  static class DocumentOnly {}

  @RestController
  static class SampleController {
    @GetMapping("/api/sample")
    String sample() {
      return "ok";
    }
  }

  @DynamicPropertySource
  static void mainForwardedHeadersStrategy(DynamicPropertyRegistry registry) {
    YamlPropertiesFactoryBean mainConfiguration = new YamlPropertiesFactoryBean();
    mainConfiguration.setResources(new FileSystemResource("src/main/resources/application.yml"));
    String strategy =
        mainConfiguration.getObject().getProperty("server.forward-headers-strategy", "none");
    registry.add("server.forward-headers-strategy", () -> strategy);
  }

  @Autowired TestRestTemplate client;
  @MockBean JwtDecoder jwtDecoder;

  @Test
  void documentIsReadableWithoutToken() {
    assertThat(client.getForEntity("/v3/api-docs", String.class).getStatusCode())
        .isEqualTo(HttpStatus.OK);
  }

  @Test
  void declaresTheBearerJwtSchemeForEveryOperation() {
    DocumentContext document = JsonPath.parse(client.getForObject("/v3/api-docs", String.class));

    assertThat(document.read("$.components.securitySchemes.bearer-jwt.type", String.class))
        .isEqualTo("http");
    assertThat(document.read("$.components.securitySchemes.bearer-jwt.scheme", String.class))
        .isEqualTo("bearer");
    assertThat(document.read("$.components.securitySchemes.bearer-jwt.bearerFormat", String.class))
        .isEqualTo("JWT");
    assertThat(document.read("$.security[0]", Map.class)).containsKey("bearer-jwt");
  }

  @Test
  void announcesTheGatewayAddressWhenReadThroughTheGateway() {
    HttpHeaders gatewayHeaders = new HttpHeaders();
    gatewayHeaders.add("X-Forwarded-Proto", "https");
    gatewayHeaders.add("X-Forwarded-Host", "gateway.example.org");
    gatewayHeaders.add("X-Forwarded-Port", "443");

    ResponseEntity<String> response =
        client.exchange(
            "/v3/api-docs", HttpMethod.GET, new HttpEntity<>(gatewayHeaders), String.class);

    assertThat(JsonPath.parse(response.getBody()).read("$.servers[0].url", String.class))
        .isEqualTo("https://gateway.example.org");
  }
}
