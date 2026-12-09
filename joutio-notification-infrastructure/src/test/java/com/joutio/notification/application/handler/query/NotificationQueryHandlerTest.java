package com.joutio.notification.application.handler.query;

import com.joutio.notification.domain.identifier.NotificationIdentifier;
import com.joutio.notification.domain.identifier.NotificationSourceIdentifier;
import com.joutio.notification.domain.identifier.PlayerIdentifier;
import com.joutio.notification.domain.model.NotificationCategory;
import com.joutio.notification.domain.model.NotificationType;
import com.joutio.notification.domain.port.out.NotificationInboxRepositoryPort;
import com.joutio.notification.domain.port.out.NotificationPreferencesRepositoryPort;
import com.joutio.notification.domain.port.out.NotificationRepositoryPort;
import com.joutio.notification.domain.query.Notification;
import com.joutio.notification.domain.query.NotificationPreferences;
import com.joutio.notification.domain.query.NotificationQuery;
import org.junit.jupiter.api.Test;

import java.time.Instant;
import java.util.Optional;

import static org.assertj.core.api.Assertions.assertThat;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.never;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

class NotificationQueryHandlerTest {

    private static final Instant AT = Instant.parse("2026-12-03T10:00:00Z");
    private static final PlayerIdentifier BOB = new PlayerIdentifier("bob");
    private static final PlayerIdentifier ALICE = new PlayerIdentifier("alice");

    private final NotificationRepositoryPort notifications = mock(NotificationRepositoryPort.class);
    private final NotificationInboxRepositoryPort inboxes = mock(NotificationInboxRepositoryPort.class);
    private final NotificationPreferencesRepositoryPort preferences = mock(NotificationPreferencesRepositoryPort.class);
    private final NotificationQueryHandler handler = new NotificationQueryHandler(notifications, inboxes, preferences);

    @Test
    void aNotification_isServedToItsRecipientOnly() {
        Notification bobs = new Notification(
                new NotificationIdentifier("n1"),
                BOB,
                NotificationType.FOLLOW,
                ALICE,
                new NotificationSourceIdentifier("alice"),
                null,
                null,
                null,
                null,
                null,
                AT,
                0);
        when(notifications.find(bobs.notificationId())).thenReturn(Optional.of(bobs));

        assertThat(handler.handle(new NotificationQuery.GetNotificationQuery(BOB, bobs.notificationId()))).isEqualTo(bobs);
        assertThat(handler.handle(new NotificationQuery.GetNotificationQuery(ALICE, bobs.notificationId()))).isNull();
    }

    @Test
    void preferences_areAllEnabledBeforeAnyChange() {
        when(preferences.find(BOB)).thenReturn(Optional.empty());

        NotificationPreferences served = handler.handle(new NotificationQuery.GetNotificationPreferencesQuery(BOB));

        assertThat(served.enabled(NotificationCategory.ROOM)).isTrue();
        assertThat(served.version()).isEqualTo(-1);
    }

    @Test
    void anEmptyInbox_startsAtVersionMinusOne() {
        when(inboxes.find(BOB)).thenReturn(Optional.empty());

        assertThat(handler.handle(new NotificationQuery.GetNotificationInboxQuery(BOB)).version()).isEqualTo(-1);
    }
}
