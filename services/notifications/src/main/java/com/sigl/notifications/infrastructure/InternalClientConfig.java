package com.sigl.notifications.infrastructure;

import org.springframework.beans.factory.annotation.Value;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;
import org.springframework.security.authentication.AnonymousAuthenticationToken;
import org.springframework.security.core.Authentication;
import org.springframework.security.core.authority.AuthorityUtils;
import org.springframework.security.oauth2.client.AuthorizedClientServiceOAuth2AuthorizedClientManager;
import org.springframework.security.oauth2.client.OAuth2AuthorizedClientManager;
import org.springframework.security.oauth2.client.OAuth2AuthorizedClientProviderBuilder;
import org.springframework.security.oauth2.client.OAuth2AuthorizedClientService;
import org.springframework.security.oauth2.client.registration.ClientRegistrationRepository;
import org.springframework.security.oauth2.client.web.client.OAuth2ClientHttpRequestInterceptor;
import org.springframework.web.client.RestClient;

/**
 * Calls to other services' /internal/** routes carry the token of this service's Keycloak service
 * account (client credentials), never a user token. Spring Security obtains, caches and renews it.
 */
@Configuration
class InternalClientConfig {

  static final String REGISTRATION_ID = "service-account";

  /** Events are consumed outside any HTTP request, so the token belongs to the service itself. */
  private static final Authentication SERVICE_PRINCIPAL =
      new AnonymousAuthenticationToken(
          "notifications", "notifications", AuthorityUtils.createAuthorityList("ROLE_SERVICE"));

  @Bean
  OAuth2AuthorizedClientManager serviceAccountClientManager(
      ClientRegistrationRepository registrations, OAuth2AuthorizedClientService authorizedClients) {
    AuthorizedClientServiceOAuth2AuthorizedClientManager manager =
        new AuthorizedClientServiceOAuth2AuthorizedClientManager(registrations, authorizedClients);
    manager.setAuthorizedClientProvider(
        OAuth2AuthorizedClientProviderBuilder.builder().clientCredentials().build());
    return manager;
  }

  @Bean
  RestClient apprenticesClient(
      RestClient.Builder builder,
      OAuth2AuthorizedClientManager serviceAccountClientManager,
      @Value("${sigl.apprentices.base-url}") String baseUrl) {
    return builder
        .clone()
        .baseUrl(baseUrl)
        .requestInterceptor(serviceAccountInterceptor(serviceAccountClientManager))
        .build();
  }

  /** The Keycloak admin API, read with the same service account (role view-users). */
  @Bean
  RestClient keycloakUsersClient(
      RestClient.Builder builder,
      OAuth2AuthorizedClientManager serviceAccountClientManager,
      @Value("${sigl.keycloak.admin-users-uri}") String adminUsersUri) {
    return builder
        .clone()
        .baseUrl(adminUsersUri)
        .requestInterceptor(serviceAccountInterceptor(serviceAccountClientManager))
        .build();
  }

  static OAuth2ClientHttpRequestInterceptor serviceAccountInterceptor(
      OAuth2AuthorizedClientManager manager) {
    OAuth2ClientHttpRequestInterceptor interceptor = new OAuth2ClientHttpRequestInterceptor(manager);
    interceptor.setClientRegistrationIdResolver(request -> REGISTRATION_ID);
    interceptor.setPrincipalResolver(request -> SERVICE_PRINCIPAL);
    return interceptor;
  }
}
