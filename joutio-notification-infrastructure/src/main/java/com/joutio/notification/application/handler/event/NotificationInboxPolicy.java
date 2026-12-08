package com.joutio.notification.application.handler.event;

import com.joutio.notification.domain.command.NotificationInboxCommand.CountUnreadNotificationCommand;
import com.joutio.notification.domain.event.NotificationEvent;
import org.axonframework.commandhandling.gateway.CommandGateway;
import org.axonframework.config.ProcessingGroup;
import org.axonframework.eventhandling.DisallowReplay;
import org.axonframework.eventhandling.EventHandler;
import org.springframework.stereotype.Component;

import java.time.Instant;

/**
 * Compte les notifications non lues dans la boîte de leur destinataire ({@code NotificationInboxAggregate}) : créée ou
 * repassée non lue, elle compte ; lue ou supprimée, plus. « Tout lire » et « tout supprimer » passent par les
 * commandes unitaires. Les commandes nomment leur notification : l'agrégat ne compte rien deux fois.
 */
@Component
@DisallowReplay
@ProcessingGroup("notification-inbox-policy")
public class NotificationInboxPolicy {

    private final CommandGateway commands;

    public NotificationInboxPolicy(CommandGateway commands) {
        this.commands = commands;
    }

    @EventHandler
    public void on(NotificationEvent.NotificationCreatedEvent event) {
        count(event, true, event.createdAt());
    }

    @EventHandler
    public void on(NotificationEvent.NotificationReadEvent event) {
        count(event, false, event.readAt());
    }

    @EventHandler
    public void on(NotificationEvent.NotificationUnreadEvent event) {
        count(event, true, event.unreadAt());
    }

    @EventHandler
    public void on(NotificationEvent.NotificationDeletedEvent event) {
        count(event, false, event.deletedAt());
    }

    private void count(NotificationEvent event, boolean unread, Instant at) {
        commands.send(CountUnreadNotificationCommand.of(event.userId(), event.notificationId(), unread, at));
    }
}
