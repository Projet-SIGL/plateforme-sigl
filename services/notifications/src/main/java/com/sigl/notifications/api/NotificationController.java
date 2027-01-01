package com.sigl.notifications.api;

import com.sigl.notifications.application.NotificationService;
import com.sigl.notifications.domain.Notification;
import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.responses.ApiResponse;
import java.time.Instant;
import java.util.List;
import java.util.UUID;
import org.springframework.security.core.annotation.AuthenticationPrincipal;
import org.springframework.security.oauth2.jwt.Jwt;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PatchMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

@RestController
@RequestMapping("/api/notifications")
class NotificationController {

  record NotificationResponse(
      String notificationId,
      String eventType,
      String message,
      String link,
      boolean read,
      Instant createdAt) {

    static NotificationResponse of(Notification n) {
      return new NotificationResponse(
          n.getId(), n.getEventType(), n.getMessage(), n.getLink(), n.isRead(), n.getCreatedAt());
    }
  }

  private final NotificationService service;

  NotificationController(NotificationService service) {
    this.service = service;
  }

  @GetMapping
  @Operation(summary = "Read my 100 latest notifications, most recent first")
  List<NotificationResponse> mine(@AuthenticationPrincipal Jwt jwt) {
    return service.latestOf(UUID.fromString(jwt.getSubject())).stream()
        .map(NotificationResponse::of)
        .toList();
  }

  @PatchMapping("/{id}/lecture")
  @Operation(summary = "Mark one of my notifications as read")
  @ApiResponse(responseCode = "200", description = "Notification marked as read")
  @ApiResponse(responseCode = "403", description = "Notification of another user")
  @ApiResponse(responseCode = "404", description = "Unknown notification")
  NotificationResponse markRead(@AuthenticationPrincipal Jwt jwt, @PathVariable String id) {
    return NotificationResponse.of(service.markRead(UUID.fromString(jwt.getSubject()), id));
  }
}
