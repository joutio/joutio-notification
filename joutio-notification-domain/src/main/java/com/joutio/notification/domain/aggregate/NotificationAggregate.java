package com.joutio.notification.domain.aggregate;

import com.joutio.notification.domain.command.NotificationCommand;
import com.joutio.notification.domain.event.NotificationEvent;
import com.joutio.notification.domain.exception.NotificationProblems;
import com.joutio.notification.domain.identifier.GameIdentifier;
import com.joutio.notification.domain.identifier.NotificationIdentifier;
import com.joutio.notification.domain.identifier.PlayerIdentifier;
import org.axonframework.commandhandling.CommandHandler;
import org.axonframework.eventsourcing.EventSourcingHandler;
import org.axonframework.modelling.command.AggregateIdentifier;
import org.axonframework.modelling.command.AggregateLifecycle;
import org.axonframework.spring.stereotype.Aggregate;
import org.jmolecules.ddd.types.AggregateRoot;
import org.jspecify.annotations.Nullable;

import java.time.Instant;

/**
 * Une notification d'un joueur, créée par l'ingestion d'un événement d'un autre contexte. Seul son destinataire la lit,
 * la repasse en non lue ou la supprime ; l'ingestion l'expire et lui rattache une partie. Un type anonyme ne garde
 * jamais d'acteur. La suppression marque l'agrégat supprimé.
 */
@Aggregate
public class NotificationAggregate implements AggregateRoot<NotificationAggregate, NotificationIdentifier> {

    @AggregateIdentifier
    private NotificationIdentifier notificationId;
    private PlayerIdentifier recipientId;
    private boolean read;
    private @Nullable Instant expiresAt;
    private @Nullable GameIdentifier gameId;

    protected NotificationAggregate() {
    }

    @CommandHandler
    public NotificationAggregate(NotificationCommand.CreateNotificationCommand command) {
        if (command.type().anonymous() && command.actor() != null) {
            throw new NotificationProblems.AnonymousNotificationActorProblem(command.notificationId().value());
        }
        AggregateLifecycle.apply(new NotificationEvent.NotificationCreatedEvent(
                command.notificationId(),
                command.recipientId(),
                command.type(),
                command.actor(),
                command.sourceId(),
                command.topicId(),
                command.gameId(),
                command.topicUnpublishReason(),
                command.expiresAt(),
                command.createdAt()));
    }

    @Override
    public NotificationIdentifier getId() {
        return notificationId;
    }

    @CommandHandler
    public void handle(NotificationCommand.MarkNotificationReadCommand command) {
        requireRecipient(command.requestedBy());
        if (read) {
            return;
        }
        AggregateLifecycle.apply(new NotificationEvent.NotificationReadEvent(
                notificationId,
                recipientId,
                command.readAt()));
    }

    @CommandHandler
    public void handle(NotificationCommand.MarkNotificationUnreadCommand command) {
        requireRecipient(command.requestedBy());
        if (!read) {
            return;
        }
        AggregateLifecycle.apply(new NotificationEvent.NotificationUnreadEvent(
                notificationId,
                recipientId,
                command.unreadAt()));
    }

    /** Sans effet si l'action avait déjà expiré à cette date. */
    @CommandHandler
    public void handle(NotificationCommand.ExpireNotificationCommand command) {
        if (expiresAt != null && !expiresAt.isAfter(command.expiredAt())) {
            return;
        }
        AggregateLifecycle.apply(new NotificationEvent.NotificationExpiredEvent(
                notificationId,
                recipientId,
                command.expiredAt()));
    }

    @CommandHandler
    public void handle(NotificationCommand.AttachNotificationGameCommand command) {
        if (command.gameId().equals(gameId)) {
            return;
        }
        AggregateLifecycle.apply(new NotificationEvent.NotificationGameAttachedEvent(
                notificationId,
                recipientId,
                command.gameId()));
    }

    @CommandHandler
    public void handle(NotificationCommand.DeleteNotificationCommand command) {
        requireRecipient(command.requestedBy());
        AggregateLifecycle.apply(new NotificationEvent.NotificationDeletedEvent(
                notificationId,
                recipientId,
                command.deletedAt()));
    }

    private void requireRecipient(PlayerIdentifier requestedBy) {
        if (!recipientId.equals(requestedBy)) {
            throw new NotificationProblems.NotNotificationRecipientProblem(notificationId.value(), requestedBy.value());
        }
    }

    @EventSourcingHandler
    void on(NotificationEvent.NotificationCreatedEvent event) {
        this.notificationId = event.notificationId();
        this.recipientId = event.recipientId();
        this.expiresAt = event.expiresAt();
        this.gameId = event.gameId();
    }

    @EventSourcingHandler
    void on(NotificationEvent.NotificationReadEvent event) {
        this.read = true;
    }

    @EventSourcingHandler
    void on(NotificationEvent.NotificationUnreadEvent event) {
        this.read = false;
    }

    @EventSourcingHandler
    void on(NotificationEvent.NotificationExpiredEvent event) {
        this.expiresAt = event.expiredAt();
    }

    @EventSourcingHandler
    void on(NotificationEvent.NotificationGameAttachedEvent event) {
        this.gameId = event.gameId();
    }

    @EventSourcingHandler
    void on(NotificationEvent.NotificationDeletedEvent event) {
        AggregateLifecycle.markDeleted();
    }
}
