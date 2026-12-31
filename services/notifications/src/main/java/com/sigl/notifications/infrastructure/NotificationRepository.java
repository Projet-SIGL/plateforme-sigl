package com.sigl.notifications.infrastructure;

import com.sigl.notifications.domain.Notification;
import java.util.List;
import java.util.UUID;
import org.springframework.data.mongodb.repository.MongoRepository;

public interface NotificationRepository extends MongoRepository<Notification, String> {

  boolean existsByEventIdAndRecipientId(String eventId, UUID recipientId);

  List<Notification> findByRecipientId(UUID recipientId);
}
