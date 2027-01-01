package com.sigl.notifications.api;

import com.sigl.notifications.application.NotificationPreferencesService;
import com.sigl.notifications.domain.ChannelChoice;
import com.sigl.notifications.domain.InvalidRequestException;
import com.sigl.notifications.domain.NotificationCategory;
import com.sigl.notifications.domain.NotificationPreferences;
import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.responses.ApiResponse;
import jakarta.validation.Valid;
import jakarta.validation.constraints.NotNull;
import java.util.EnumMap;
import java.util.List;
import java.util.Map;
import java.util.UUID;
import org.springframework.security.core.annotation.AuthenticationPrincipal;
import org.springframework.security.oauth2.jwt.Jwt;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PutMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

/** The user always comes from the token: no route can target the preferences of someone else. */
@RestController
@RequestMapping("/api/notifications/preferences")
class NotificationPreferencesController {

  /** Boxed booleans: a missing channel is an error, not an implicit "off". */
  record Preference(
      @NotNull NotificationCategory category, @NotNull Boolean inPlatform, @NotNull Boolean email) {}

  record PreferencesBody(@NotNull List<@NotNull @Valid Preference> preferences) {

    static PreferencesBody of(NotificationPreferences preferences) {
      return new PreferencesBody(
          preferences.allChoices().entrySet().stream()
              .map(e -> new Preference(e.getKey(), e.getValue().inPlatform(), e.getValue().email()))
              .toList());
    }

    Map<NotificationCategory, ChannelChoice> toChoices() {
      Map<NotificationCategory, ChannelChoice> choices = new EnumMap<>(NotificationCategory.class);
      for (Preference p : preferences) {
        if (choices.put(p.category(), new ChannelChoice(p.inPlatform(), p.email())) != null) {
          throw new InvalidRequestException("Category given twice: " + p.category());
        }
      }
      return choices;
    }
  }

  private final NotificationPreferencesService service;

  NotificationPreferencesController(NotificationPreferencesService service) {
    this.service = service;
  }

  @GetMapping
  @Operation(summary = "Read my notification preferences (both channels are on by default)")
  PreferencesBody read(@AuthenticationPrincipal Jwt jwt) {
    return PreferencesBody.of(service.of(UUID.fromString(jwt.getSubject())));
  }

  @PutMapping
  @Operation(summary = "Replace my notification preferences; every category is required once")
  @ApiResponse(responseCode = "200", description = "Preferences saved")
  @ApiResponse(responseCode = "400", description = "Missing, repeated or unknown category")
  PreferencesBody replace(
      @AuthenticationPrincipal Jwt jwt, @Valid @RequestBody PreferencesBody body) {
    return PreferencesBody.of(
        service.replace(UUID.fromString(jwt.getSubject()), body.toChoices()));
  }
}
