package com.joutio.notification.application.service;

import com.joutio.notification.domain.command.NotificationCommand;
import com.joutio.notification.domain.port.out.NotificationRepositoryPort;
import com.joutio.notification.domain.query.Notification;
import org.axonframework.commandhandling.CommandHandler;
import org.axonframework.commandhandling.gateway.CommandGateway;
import org.jmolecules.ddd.annotation.Service;
import org.springframework.stereotype.Component;

/**
 * « Tout lire » et « tout supprimer », sans état : une commande unitaire par notification du joueur, chacune vérifiée
 * par son agrégat.
 */
@Service
@Component
public class NotificationCommandService {

    private final NotificationRepositoryPort notifications;
    private final CommandGateway commands;

    public NotificationCommandService(NotificationRepositoryPort notifications, CommandGateway commands) {
        this.notifications = notifications;
        this.commands = commands;
    }

    @CommandHandler
    public void handle(NotificationCommand.MarkAllNotificationsReadCommand command) {
        for (Notification notification : notifications.findUnread(command.recipientId())) {
            commands.send(new NotificationCommand.MarkNotificationReadCommand(
                    notification.notificationId(),
                    command.recipientId(),
                    command.readAt()));
        }
    }

    @CommandHandler
    public void handle(NotificationCommand.DeleteAllNotificationsCommand command) {
        for (Notification notification : notifications.findByRecipient(command.recipientId())) {
            commands.send(new NotificationCommand.DeleteNotificationCommand(
                    notification.notificationId(),
                    command.recipientId(),
                    command.deletedAt()));
        }
    }
}
