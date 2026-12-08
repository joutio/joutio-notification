package com.joutio.notification.application.handler.event;

import com.joutio.notification.domain.command.NotificationInboxCommand.CountUnreadNotificationCommand;
import com.joutio.notification.domain.event.NotificationEvent;
import com.joutio.notification.domain.model.Notification;
import com.joutio.notification.domain.model.NotificationType;
import org.axonframework.commandhandling.gateway.CommandGateway;
import org.junit.jupiter.api.Test;

import java.time.Instant;

import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.verify;

class NotificationInboxPolicyTest {

    private static final Instant AT = Instant.parse("2026-12-03T10:00:00Z");
    private static final Notification NOTIFICATION = Notification.builder()
            .notificationId("n1").userId("u1").type(NotificationType.FOLLOW).createdAt(AT).build();

    private final CommandGateway commands = mock(CommandGateway.class);
    private final NotificationInboxPolicy policy = new NotificationInboxPolicy(commands);

    @Test
    void countsCreatedAndUnreadNotifications() {
        policy.on(new NotificationEvent.NotificationCreatedEvent("n1", "u1", NotificationType.FOLLOW, "u2", "Bob",
                "follow-1", null, null, null, AT, NOTIFICATION));
        policy.on(new NotificationEvent.NotificationUnreadEvent("n2", "u1", AT, NOTIFICATION));

        verify(commands).send(CountUnreadNotificationCommand.of("u1", "n1", true, AT));
        verify(commands).send(CountUnreadNotificationCommand.of("u1", "n2", true, AT));
    }

    @Test
    void uncountsReadAndDeletedNotifications() {
        policy.on(new NotificationEvent.NotificationReadEvent("n1", "u1", AT, NOTIFICATION));
        policy.on(new NotificationEvent.NotificationDeletedEvent("n2", "u1", AT));

        verify(commands).send(CountUnreadNotificationCommand.of("u1", "n1", false, AT));
        verify(commands).send(CountUnreadNotificationCommand.of("u1", "n2", false, AT));
    }
}
