package com.sigl.appreciations.api;

import static org.assertj.core.api.Assertions.assertThat;
import static org.springframework.security.test.web.servlet.request.SecurityMockMvcRequestPostProcessors.jwt;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

import java.util.List;
import java.util.Map;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.autoconfigure.web.servlet.WebMvcTest;
import org.springframework.boot.test.mock.mockito.MockBean;
import org.springframework.context.annotation.Import;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.security.core.GrantedAuthority;
import org.springframework.security.oauth2.jwt.Jwt;
import org.springframework.security.oauth2.jwt.JwtDecoder;
import org.springframework.test.web.servlet.MockMvc;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.RestController;

@WebMvcTest(SecurityConfigTest.Probe.class)
@Import({SecurityConfig.class, SecurityConfigTest.Probe.class})
class SecurityConfigTest {

  @RestController
  static class Probe {
    @GetMapping("/probe")
    String probe() {
      return "ok";
    }

    @GetMapping("/internal/probe")
    String internal() {
      return "ok";
    }

    @GetMapping("/restricted")
    @PreAuthorize("hasRole('HR')")
    String restricted() {
      return "ok";
    }
  }

  @Autowired MockMvc mvc;
  @MockBean JwtDecoder jwtDecoder;

  @Test
  void anonymousCallsAreRejected() throws Exception {
    mvc.perform(get("/probe")).andExpect(status().isUnauthorized());
  }

  @Test
  void aTokenIsEnough() throws Exception {
    mvc.perform(get("/probe").with(jwt())).andExpect(status().isOk());
  }

  @Test
  void internalRoutesAreNeverExposed() throws Exception {
    mvc.perform(get("/internal/probe").with(jwt())).andExpect(status().isForbidden());
  }

  @Test
  void methodSecurityIsEnforced() throws Exception {
    mvc.perform(get("/restricted").with(jwt())).andExpect(status().isForbidden());
  }

  @Test
  void realmRolesBecomeAuthorities() {
    Jwt token =
        Jwt.withTokenValue("t")
            .header("alg", "none")
            .claim("realm_access", Map.of("roles", List.of("HR", "MASTER")))
            .build();

    List<String> authorities =
        SecurityConfig.converter().convert(token).getAuthorities().stream()
            .map(GrantedAuthority::getAuthority)
            .toList();

    assertThat(authorities).containsExactlyInAnyOrder("ROLE_HR", "ROLE_MASTER");
  }

  @Test
  void aTokenWithoutRealmRolesHasNoAuthority() {
    Jwt token = Jwt.withTokenValue("t").header("alg", "none").claim("sub", "x").build();

    assertThat(SecurityConfig.converter().convert(token).getAuthorities()).isEmpty();
  }
}
