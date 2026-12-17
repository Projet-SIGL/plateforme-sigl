package com.sigl.apprentis.api;

import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

import com.sigl.apprentis.domain.ForbiddenActionException;
import com.sigl.apprentis.domain.IllegalTransitionException;
import com.sigl.apprentis.domain.InvalidRequestException;
import com.sigl.apprentis.domain.NotFoundException;
import com.sigl.apprentis.domain.ServiceUnavailableException;
import org.junit.jupiter.api.Test;
import org.springframework.test.web.servlet.MockMvc;
import org.springframework.test.web.servlet.setup.MockMvcBuilders;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.RestController;

class ApiExceptionHandlerTest {

  @RestController
  static class Thrower {
    @GetMapping("/invalid")
    void invalid() {
      throw new InvalidRequestException("invalid");
    }

    @GetMapping("/forbidden")
    void forbidden() {
      throw new ForbiddenActionException("forbidden");
    }

    @GetMapping("/missing")
    void missing() {
      throw new NotFoundException("missing");
    }

    @GetMapping("/conflict")
    void conflict() {
      throw new IllegalTransitionException("conflict");
    }

    @GetMapping("/unavailable")
    void unavailable() {
      throw new ServiceUnavailableException("unavailable", new RuntimeException());
    }
  }

  private final MockMvc mvc =
      MockMvcBuilders.standaloneSetup(new Thrower()).setControllerAdvice(new ApiExceptionHandler()).build();

  @Test
  void mapsDomainExceptionsToHttpStatuses() throws Exception {
    mvc.perform(get("/invalid")).andExpect(status().isBadRequest());
    mvc.perform(get("/forbidden")).andExpect(status().isForbidden());
    mvc.perform(get("/missing")).andExpect(status().isNotFound());
    mvc.perform(get("/conflict")).andExpect(status().isConflict());
    mvc.perform(get("/unavailable")).andExpect(status().isServiceUnavailable());
  }
}
