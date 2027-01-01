package com.sigl.notifications.domain;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;

import org.junit.jupiter.api.Test;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.CsvSource;
import org.junit.jupiter.params.provider.EnumSource;

class ReminderSettingTest {

  @ParameterizedTest
  @CsvSource({"MILESTONE_DUE,1", "MILESTONE_DUE,7", "MEETING_TOMORROW,1", "APPRAISAL_DUE,1", "APPRAISAL_DUE,30"})
  void acceptsTheBoundsOfTheLeadTime(ReminderType type, int leadDays) {
    assertThat(new ReminderSetting(type, true, leadDays).getLeadDays()).isEqualTo(leadDays);
  }

  @ParameterizedTest
  @CsvSource({
    "MILESTONE_DUE,0", "MILESTONE_DUE,8", "MEETING_TOMORROW,0", "MEETING_TOMORROW,2", "APPRAISAL_DUE,0", "APPRAISAL_DUE,31"
  })
  void rejectsALeadTimeOutOfBounds(ReminderType type, int leadDays) {
    assertThatThrownBy(() -> new ReminderSetting(type, true, leadDays))
        .isInstanceOf(InvalidRequestException.class);
  }

  @Test
  void rejectsAMissingType() {
    assertThatThrownBy(() -> new ReminderSetting(null, true, 1))
        .isInstanceOf(InvalidRequestException.class);
  }

  @ParameterizedTest
  @EnumSource(ReminderType.class)
  void isOffByDefault(ReminderType type) {
    assertThat(ReminderSetting.defaultOf(type).isEnabled()).isFalse();
  }

  @Test
  void usesTheDefaultLeadTimesOfTheStory() {
    assertThat(ReminderSetting.defaultOf(ReminderType.MILESTONE_DUE).getLeadDays()).isEqualTo(3);
    assertThat(ReminderSetting.defaultOf(ReminderType.MEETING_TOMORROW).getLeadDays()).isEqualTo(1);
    assertThat(ReminderSetting.defaultOf(ReminderType.APPRAISAL_DUE).getLeadDays()).isEqualTo(7);
  }
}
