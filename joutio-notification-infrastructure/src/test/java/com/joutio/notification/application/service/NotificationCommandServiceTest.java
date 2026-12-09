package com.joutio.notification.application.service;

import com.joutio.notification.domain.command.NotificationCommand;
import com.joutio.notification.domain.identifier.NotificationIdentifier;
import com.joutio.notification.domain.identifier.NotificationSourceIdentifier;
import com.joutio.notification.domain.identifier.PlayerIdentifier;
import com.joutio.notification.domain.model.NotificationType;
import com.joutio.notification.domain.port.out.NotificationRepositoryPort;
import com.joutio.notification.domain.query.Notification;
import org.axonframework.commandhandling.gateway.CommandGateway;
import org.junit.jupiter.api.Test;

import java.time.Instant;
import java.util.List;

import static org.assertj.core.api.Assertions.assertThat;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.never;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

class NotificationCommandServiceTest {

    private static final Instant AT = Instant.parse("2026-12-03T10:00:00Z");
    private static final PlayerIdentifier BOB = new PlayerIdentifier("bob");
    private static final PlayerIdentifier ALICE = new PlayerIdentifier("alice");

    private final NotificationRepositoryPort notifications = mock(NotificationRepositoryPort.class);
    private final CommandGateway commands = mock(CommandGateway.class);
    private final NotificationCommandService service = new NotificationCommandService(notifications, commands);

    @Test
    void markAllRead_sendsOneCommandPerUnreadNotification() {
        when(notifications.findUnread(BOB)).thenReturn(List.of(new Notification(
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
                0)));

        service.handle(new NotificationCommand.MarkAllNotificationsReadCommand(BOB, AT));

        verify(commands).send(new NotificationCommand.MarkNotificationReadCommand(
                new NotificationIdentifier("n1"),
                BOB,
                AT));
    }

    @Test
    void deleteAll_sendsOneCommandPerNotification() {
        when(notifications.findByRecipient(BOB)).thenReturn(List.of(new Notification(
                new NotificationIdentifier("n1"),
                BOB,
                NotificationType.FOLLOW,
                ALICE,
                new NotificationSourceIdentifier("alice"),
                null,
                null,
                null,
                null,
                AT,
                AT,
                0)));

        service.handle(new NotificationCommand.DeleteAllNotificationsCommand(BOB, AT));

        verify(commands).send(new NotificationCommand.DeleteNotificationCommand(
                new NotificationIdentifier("n1"),
                BOB,
                AT));
    }
}
