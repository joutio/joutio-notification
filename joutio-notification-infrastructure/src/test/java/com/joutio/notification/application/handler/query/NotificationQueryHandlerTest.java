package com.joutio.notification.application.handler.query;

import com.joutio.notification.application.port.out.NotificationInboxRepositoryPort;
import com.joutio.notification.application.port.out.NotificationPreferencesRepositoryPort;
import com.joutio.notification.application.port.out.NotificationRepositoryPort;
import com.joutio.notification.domain.identifier.PlayerIdentifier;
import com.joutio.notification.domain.model.NotificationCategory;
import com.joutio.notification.domain.query.NotificationPreferences;
import com.joutio.notification.domain.query.NotificationQuery;
import org.junit.jupiter.api.Test;

import java.time.Instant;
import java.util.Optional;

import static org.assertj.core.api.Assertions.assertThat;
import static org.mockito.Mockito.mock;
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
