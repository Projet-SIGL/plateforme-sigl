package com.sigl.notifications.infrastructure;

import com.sigl.notifications.domain.ReminderSetting;
import com.sigl.notifications.domain.ReminderType;
import org.springframework.data.mongodb.repository.MongoRepository;

public interface ReminderSettingRepository extends MongoRepository<ReminderSetting, ReminderType> {}
