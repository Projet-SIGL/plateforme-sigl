package com.sigl.notifications.application;

import static org.assertj.core.api.Assertions.assertThatThrownBy;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.eq;
import static org.mockito.Mockito.doThrow;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.never;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.verifyNoInteractions;
import static org.mockito.Mockito.when;

import com.sigl.notifications.domain.ChannelChoice;
import com.sigl.notifications.domain.EmailStatus;
import com.sigl.notifications.domain.Notification;
import com.sigl.notifications.domain.NotificationCategory;
import com.sigl.notifications.domain.NotificationPreferences;
import com.sigl.notifications.infrastructure.NotificationPreferencesRepository;
import com.sigl.notifications.infrastructure.NotificationRepository;
import java.time.Clock;
import java.util.List;
import java.util.Map;
import java.util.Optional;
import java.util.UUID;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.springframework.mail.MailSendException;

/** Failure and retry paths; the nominal paths run against real services in the messaging tests. */
class NotificationDispatcherTest {

  private static final String EVENT_ID = "evt-1";

  private final UUID first = UUID.randomUUID();
  private final UUID second = UUID.randomUUID();

  private final NotificationPreferencesRepository preferences =
      mock(NotificationPreferencesRepository.class);
  private final NotificationRepository notifications = mock(NotificationRepository.class);
  private final UserEmailDirectory emails = mock(UserEmailDirectory.class);
  private final EmailSender emailSender = mock(EmailSender.class);
  private final NotificationDispatcher dispatcher =
      new NotificationDispatcher(
          preferences,
          notifications,
          new NotificationStore(notifications),
          emails,
          emailSender,
          Clock.systemUTC());

  @BeforeEach
  void setUp() {
    when(notifications.save(any())).thenAnswer(invocation -> invocation.getArgument(0));
    when(emails.emailOf(first)).thenReturn(Optional.of("first@example.invalid"));
    when(emails.emailOf(second)).thenReturn(Optional.of("second@example.invalid"));
  }

  @Test
  void handlesTheOtherRecipientsThenReportsAFailedEmail() {
    doThrow(new MailSendException("relay down"))
        .when(emailSender)
        .send(eq("first@example.invalid"), any(), any());

    assertThatThrownBy(() -> dispatcher.dispatch(requestFor(first, second)))
        .isInstanceOf(MailSendException.class);

    verify(emailSender).send(eq("second@example.invalid"), any(), any());
    // Only the second e-mail is settled: the first one stays pending for the next attempt.
    verify(notifications).findAndSetEmailStatusById(any(), eq(EmailStatus.SENT));
  }

  @Test
  void sendsOnlyThePendingEmailWhenTheEventIsRetried() {
    Notification alreadySent = mock(Notification.class);
    when(alreadySent.getEmailStatus()).thenReturn(EmailStatus.SENT);
    when(notifications.findByEventIdAndRecipientId(EVENT_ID, first))
        .thenReturn(Optional.of(alreadySent));

    dispatcher.dispatch(requestFor(first, second));

    verify(emailSender, never()).send(eq("first@example.invalid"), any(), any());
    verify(emailSender).send(eq("second@example.invalid"), any(), any());
  }

  @Test
  void settlesTheEmailOfARecipientWithoutAddress() {
    when(emails.emailOf(first)).thenReturn(Optional.empty());

    dispatcher.dispatch(requestFor(first));

    verifyNoInteractions(emailSender);
    verify(notifications).findAndSetEmailStatusById(any(), eq(EmailStatus.NO_ADDRESS));
  }

  @Test
  void storesNothingWhenBothChannelsAreOff() {
    when(preferences.findById(first))
        .thenReturn(
            Optional.of(
                new NotificationPreferences(
                    first, Map.of(NotificationCategory.MEETING, new ChannelChoice(false, false)))));

    dispatcher.dispatch(requestFor(first));

    verify(notifications, never()).save(any());
    verifyNoInteractions(emails, emailSender);
  }

  private static NotificationRequest requestFor(UUID... recipients) {
    return new NotificationRequest(
        NotificationCategory.MEETING,
        EVENT_ID,
        "RéunionPlanifiée",
        List.of(recipients),
        "Une réunion",
        "/projets");
  }
}
