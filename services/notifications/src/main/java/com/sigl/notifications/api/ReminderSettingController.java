package com.sigl.notifications.api;

import com.sigl.notifications.application.ReminderSettingService;
import com.sigl.notifications.domain.InvalidRequestException;
import com.sigl.notifications.domain.ReminderSetting;
import com.sigl.notifications.domain.ReminderType;
import java.util.List;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PutMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

@RestController
@RequestMapping("/api/notifications/rappels")
@PreAuthorize("hasRole('ADMIN')")
class ReminderSettingController {

  /** Wrapper types tell a missing field (400) from an explicit false or 0. */
  record ReminderSettingRequest(ReminderType type, Boolean enabled, Integer leadDays) {
    static ReminderSetting toSetting(ReminderSettingRequest request) {
      if (request == null || request.enabled() == null || request.leadDays() == null) {
        throw new InvalidRequestException("A reminder setting needs a type, enabled and leadDays");
      }
      return new ReminderSetting(request.type(), request.enabled(), request.leadDays());
    }
  }

  record ReminderSettingResponse(ReminderType type, boolean enabled, int leadDays) {
    static ReminderSettingResponse of(ReminderSetting setting) {
      return new ReminderSettingResponse(
          setting.getType(), setting.isEnabled(), setting.getLeadDays());
    }
  }

  private final ReminderSettingService service;

  ReminderSettingController(ReminderSettingService service) {
    this.service = service;
  }

  @GetMapping
  List<ReminderSettingResponse> findAll() {
    return toResponses(service.findAll());
  }

  @PutMapping
  List<ReminderSettingResponse> replaceAll(@RequestBody List<ReminderSettingRequest> request) {
    return toResponses(
        service.replaceAll(request.stream().map(ReminderSettingRequest::toSetting).toList()));
  }

  private static List<ReminderSettingResponse> toResponses(List<ReminderSetting> settings) {
    return settings.stream().map(ReminderSettingResponse::of).toList();
  }
}
