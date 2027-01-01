package com.sigl.notifications.infrastructure;

import com.sigl.notifications.domain.NotificationPreferences;
import java.util.UUID;
import org.springframework.data.mongodb.repository.MongoRepository;

public interface NotificationPreferencesRepository
    extends MongoRepository<NotificationPreferences, UUID> {}
