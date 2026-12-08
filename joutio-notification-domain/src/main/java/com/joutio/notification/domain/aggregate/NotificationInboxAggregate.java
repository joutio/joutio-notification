package com.joutio.notification.domain.aggregate;

import com.joutio.notification.domain.command.NotificationInboxCommand;
import com.joutio.notification.domain.event.NotificationInboxEvent;
import com.joutio.notification.domain.model.NotificationInbox;
import org.axonframework.commandhandling.CommandHandler;
import org.axonframework.eventsourcing.EventSourcingHandler;
import org.axonframework.modelling.command.AggregateCreationPolicy;
import org.axonframework.modelling.command.AggregateIdentifier;
import org.axonframework.modelling.command.AggregateLifecycle;
import org.axonframework.modelling.command.CreationPolicy;
import org.axonframework.spring.stereotype.Aggregate;

import java.util.HashSet;
import java.util.Set;

/**
 * La boîte d'un joueur, identifiée par {@code inbox:userId} : ses notifications non lues. Elle garde les notifications
 * comptées, si bien qu'une commande rejouée ne compte rien deux fois. Séparée des notifications, un agrégat chacune,
 * pour que la pastille lise un seul compteur.
 */
@Aggregate
public class NotificationInboxAggregate {

    @AggregateIdentifier
    private String inboxId;
    private final Set<String> unread = new HashSet<>();

    protected NotificationInboxAggregate() {
    }

    @CommandHandler
    @CreationPolicy(AggregateCreationPolicy.CREATE_IF_MISSING)
    public void handle(NotificationInboxCommand.CountUnreadNotificationCommand command) {
        if (command.unread() == unread.contains(command.notificationId())) {
            return;
        }
        int count = unread.size() + (command.unread() ? 1 : -1);
        AggregateLifecycle.apply(new NotificationInboxEvent.NotificationInboxChangedEvent(command.userId(),
                command.notificationId(), command.unread(),
                new NotificationInbox(command.userId(), count, nextVersion()), command.at()));
    }

    @EventSourcingHandler
    void on(NotificationInboxEvent.NotificationInboxChangedEvent event) {
        this.inboxId = NotificationInboxCommand.inboxId(event.userId());
        if (event.unread()) {
            unread.add(event.notificationId());
        } else {
            unread.remove(event.notificationId());
        }
    }

    /** Séquence du prochain événement : la version qu'il porte. */
    private static long nextVersion() {
        Long current = AggregateLifecycle.getVersion();
        return current == null ? 0 : current + 1;
    }
}
