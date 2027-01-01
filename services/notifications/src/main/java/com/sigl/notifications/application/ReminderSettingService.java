package com.sigl.notifications.application;

import com.sigl.notifications.domain.InvalidRequestException;
import com.sigl.notifications.domain.ReminderSetting;
import com.sigl.notifications.domain.ReminderType;
import com.sigl.notifications.infrastructure.ReminderSettingRepository;
import java.util.Arrays;
import java.util.EnumSet;
import java.util.List;
import java.util.Set;
import org.springframework.stereotype.Service;

/** A05: the administrator switches the automatic reminders on and sets their lead time. */
@Service
public class ReminderSettingService {

  private final ReminderSettingRepository settings;

  public ReminderSettingService(ReminderSettingRepository settings) {
    this.settings = settings;
  }

  /** One setting per reminder type; a type never saved has its default setting. */
  public List<ReminderSetting> findAll() {
    return Arrays.stream(ReminderType.values()).map(this::find).toList();
  }

  public ReminderSetting find(ReminderType type) {
    return settings.findById(type).orElseGet(() -> ReminderSetting.defaultOf(type));
  }

  /** Replaces every setting at once, so each reminder type must be given exactly once. */
  public List<ReminderSetting> replaceAll(List<ReminderSetting> newSettings) {
    Set<ReminderType> types = EnumSet.noneOf(ReminderType.class);
    newSettings.forEach(setting -> types.add(setting.getType()));
    int typeCount = ReminderType.values().length;
    if (newSettings.size() != typeCount || types.size() != typeCount) {
      throw new InvalidRequestException("Each reminder type must be given exactly once");
    }
    settings.saveAll(newSettings);
    return findAll();
  }
}
