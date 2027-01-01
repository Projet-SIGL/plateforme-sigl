package com.sigl.notifications.infrastructure;

import com.sigl.notifications.domain.Notification;
import java.util.List;
import java.util.UUID;
import org.springframework.data.mongodb.repository.MongoRepository;
import org.springframework.data.mongodb.repository.Update;

public interface NotificationRepository extends MongoRepository<Notification, String> {

  boolean existsByEventIdAndRecipientId(String eventId, UUID recipientId);

  List<Notification> findByRecipientId(UUID recipientId);

  List<Notification> findTop100ByRecipientIdOrderByCreatedAtDesc(UUID recipientId);

  /** Changes this field only, so that it never overwrites a concurrent update of the document. */
  @Update("{ '$set': { 'read': true } }")
  void findAndMarkReadById(String id);
}
