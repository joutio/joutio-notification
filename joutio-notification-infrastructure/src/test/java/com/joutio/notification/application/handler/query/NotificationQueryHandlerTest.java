package com.joutio.notification.application.handler.query;

import com.joutio.notification.domain.model.Notification;
import com.joutio.notification.domain.model.NotificationInbox;
import com.joutio.notification.domain.model.NotificationType;
import com.joutio.notification.domain.port.out.NotificationInboxRepositoryPort;
import com.joutio.notification.domain.port.out.NotificationPreferenceRepositoryPort;
import com.joutio.notification.domain.port.out.NotificationRepositoryPort;
import com.joutio.notification.domain.query.NotificationQuery.GetNotificationInboxQuery;
import com.joutio.notification.domain.query.NotificationQuery.GetNotificationQuery;
import org.junit.jupiter.api.Test;

import java.time.Instant;
import java.util.Optional;

import static org.assertj.core.api.Assertions.assertThat;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.when;

class NotificationQueryHandlerTest {

    private final NotificationRepositoryPort notifications = mock(NotificationRepositoryPort.class);
    private final NotificationInboxRepositoryPort inboxes = mock(NotificationInboxRepositoryPort.class);
    private final NotificationQueryHandler handler = new NotificationQueryHandler(notifications, inboxes,
            mock(NotificationPreferenceRepositoryPort.class));

    @Test
    void servesTheNotificationToItsRecipientOnly() {
        Notification notification = Notification.builder().notificationId("n1").userId("u1")
                .type(NotificationType.FOLLOW).createdAt(Instant.EPOCH).version(3).build();
        when(notifications.findById("n1")).thenReturn(Optional.of(notification));

        assertThat(handler.handle(new GetNotificationQuery(GetNotificationQuery.key("u1", "n1"))))
                .isEqualTo(notification);
        assertThat(handler.handle(new GetNotificationQuery("u2:n1"))).isNull();
        assertThat(handler.handle(new GetNotificationQuery("u1:unknown"))).isNull();
    }

    @Test
    void servesAnEmptyInboxAtVersionMinusOneBeforeAnyNotification() {
        when(inboxes.find("u1")).thenReturn(Optional.empty());

        assertThat(handler.handle(new GetNotificationInboxQuery("u1"))).isEqualTo(new NotificationInbox("u1", 0, -1));
    }
}
