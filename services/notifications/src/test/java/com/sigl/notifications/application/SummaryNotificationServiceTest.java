package com.sigl.notifications.application;

import static org.assertj.core.api.Assertions.assertThat;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.never;
import static org.mockito.Mockito.times;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

import com.sigl.notifications.domain.Notification;
import com.sigl.notifications.infrastructure.NotificationRepository;
import java.time.Clock;
import java.time.Instant;
import java.time.ZoneOffset;
import java.util.List;
import java.util.Optional;
import java.util.UUID;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.mockito.ArgumentCaptor;
import org.springframework.dao.DuplicateKeyException;

class SummaryNotificationServiceTest {

  private static final Instant NOW = Instant.parse("2027-02-01T09:00:00Z");
  private static final String EVENT_ID = "evt-1";

  private final UUID apprentice = UUID.randomUUID();
  private final UUID school = UUID.randomUUID();
  private final UUID tutor = UUID.randomUUID();
  private final UUID registrar = UUID.randomUUID();

  private SchoolContactDirectory schoolContacts;
  private NotificationRepository notifications;
  private SummaryNotificationService service;

  @BeforeEach
  void setUp() {
    schoolContacts = mock(SchoolContactDirectory.class);
    notifications = mock(NotificationRepository.class);
    service =
        new SummaryNotificationService(
            schoolContacts, new NotificationStore(notifications), Clock.fixed(NOW, ZoneOffset.UTC));
  }

  @Test
  void notifiesEveryContactOfTheSchoolWithALinkToTheSummaries() {
    when(schoolContacts.contactUserIdsOf(school)).thenReturn(List.of(tutor, registrar));

    service.notifySummarySent(EVENT_ID, apprentice, school);

    ArgumentCaptor<Notification> saved = ArgumentCaptor.forClass(Notification.class);
    verify(notifications, times(2)).save(saved.capture());
    assertThat(saved.getAllValues())
        .extracting(Notification::getRecipientId)
        .containsExactly(tutor, registrar);
    Notification first = saved.getAllValues().get(0);
    assertThat(first.getEventId()).isEqualTo(EVENT_ID);
    assertThat(first.getEventType()).isEqualTo("FicheSyntheseTransmise");
    assertThat(first.getLink()).isEqualTo("/apprentis/" + apprentice + "/evaluations");
    assertThat(first.isRead()).isFalse();
    assertThat(first.getCreatedAt()).isEqualTo(NOW);
  }

  @Test
  void skipsContactsAlreadyNotifiedForTheSameEvent() {
    when(schoolContacts.contactUserIdsOf(school)).thenReturn(List.of(tutor, registrar));
    when(notifications.findByEventIdAndRecipientId(EVENT_ID, tutor))
        .thenReturn(Optional.of(mock(Notification.class)));

    service.notifySummarySent(EVENT_ID, apprentice, school);

    ArgumentCaptor<Notification> saved = ArgumentCaptor.forClass(Notification.class);
    verify(notifications).save(saved.capture());
    assertThat(saved.getValue().getRecipientId()).isEqualTo(registrar);
  }

  @Test
  void ignoresANotificationStoredConcurrentlyByAnotherDelivery() {
    when(schoolContacts.contactUserIdsOf(school)).thenReturn(List.of(tutor, registrar));
    when(notifications.findByEventIdAndRecipientId(EVENT_ID, tutor))
        .thenReturn(Optional.empty(), Optional.of(mock(Notification.class)));
    when(notifications.save(any()))
        .thenThrow(new DuplicateKeyException("event_recipient"))
        .thenAnswer(invocation -> invocation.getArgument(0));

    service.notifySummarySent(EVENT_ID, apprentice, school);

    verify(notifications, times(2)).save(any());
  }

  @Test
  void notifiesNobodyWhenTheSchoolHasNoContact() {
    when(schoolContacts.contactUserIdsOf(school)).thenReturn(List.of());

    service.notifySummarySent(EVENT_ID, apprentice, school);

    verify(notifications, never()).save(any());
  }
}
