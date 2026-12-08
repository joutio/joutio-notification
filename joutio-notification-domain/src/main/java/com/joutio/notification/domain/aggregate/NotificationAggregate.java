package com.joutio.notification.domain.aggregate;

import com.joutio.notification.domain.command.NotificationCommand;
import com.joutio.notification.domain.event.NotificationEvent;
import com.joutio.notification.domain.exception.NotificationExceptions;
import com.joutio.notification.domain.model.Notification;
import org.apache.commons.lang3.StringUtils;
import org.axonframework.commandhandling.CommandHandler;
import org.axonframework.eventsourcing.EventSourcingHandler;
import org.axonframework.modelling.command.AggregateIdentifier;
import org.axonframework.modelling.command.AggregateLifecycle;
import org.axonframework.spring.stereotype.Aggregate;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;

import java.time.Instant;
import java.util.Objects;

import static org.axonframework.modelling.command.AggregateLifecycle.apply;

/**
 * NotificationAggregate — une notification personnelle (inbox).
 * <p>
 * Créée par l'ingestion d'un événement de domaine (identifiant déterministe : la relecture est idempotente). Le
 * destinataire peut la marquer lue, non lue, ou la supprimer ; personne d'autre. L'ingestion l'expire et lui rattache
 * une partie. Chaque événement porte la {@link Notification} entière, à la version de son événement. La suppression est
 * un hard delete : l'agrégat est marqué supprimé et la projection purge la ligne.
 */
@Aggregate
public class NotificationAggregate {

    private static final Logger logger = LoggerFactory.getLogger(NotificationAggregate.class);

    @AggregateIdentifier
    private String notificationId;
    private Notification notification;

    protected NotificationAggregate() {
    }

    @CommandHandler
    public NotificationAggregate(NotificationCommand.CreateNotificationCommand command) {
        if (StringUtils.isBlank(command.userId())) {
            throw new NotificationExceptions.MissingRecipientProblem(command.notificationId());
        }
        logger.debug("Creating notification: id={}, userId={}, type={}",
                command.notificationId(), command.userId(), command.type());
        String actorId = Notification.visibleActor(command.type(), command.actorId());
        Instant now = Instant.now();
        apply(new NotificationEvent.NotificationCreatedEvent(
                command.notificationId(),
                command.userId(),
                command.type(),
                actorId,
                actorId == null ? null : command.actorPseudonym(),
                command.sourceId(),
                command.topicId(),
                command.gameId(),
                command.expiresAt(),
                now,
                new Notification(command.notificationId(), command.userId(), command.type(), actorId,
                        command.sourceId(), command.topicId(), command.gameId(), command.expiresAt(), null, now,
                        nextVersion())));
    }

    @CommandHandler
    public void handle(NotificationCommand.MarkNotificationReadCommand command) {
        requireOwner(command.userId());
        if (notification.readAt() != null) {
            return;
        }
        Instant now = Instant.now();
        apply(new NotificationEvent.NotificationReadEvent(notificationId, notification.userId(), now,
                next(notification.toBuilder().readAt(now))));
    }

    /** Seul le destinataire peut repasser sa notification en non lue (idempotent). */
    @CommandHandler
    public void handle(NotificationCommand.MarkNotificationUnreadCommand command) {
        requireOwner(command.userId());
        if (notification.readAt() == null) {
            return;
        }
        apply(new NotificationEvent.NotificationUnreadEvent(notificationId, notification.userId(), Instant.now(),
                next(notification.toBuilder().readAt(null))));
    }

    /** Sans effet si l'action avait déjà expiré à cette date. */
    @CommandHandler
    public void handle(NotificationCommand.ExpireNotificationCommand command) {
        Instant expiresAt = notification.expiresAt();
        if (expiresAt != null && !expiresAt.isAfter(command.expiredAt())) {
            return;
        }
        apply(new NotificationEvent.NotificationExpiredEvent(notificationId, notification.userId(),
                command.expiredAt(), next(notification.toBuilder().expiresAt(command.expiredAt()))));
    }

    @CommandHandler
    public void handle(NotificationCommand.AttachNotificationGameCommand command) {
        if (Objects.equals(command.gameId(), notification.gameId())) {
            return;
        }
        apply(new NotificationEvent.NotificationGameAttachedEvent(notificationId, notification.userId(),
                command.gameId(), next(notification.toBuilder().gameId(command.gameId()))));
    }

    /** Seul le destinataire peut supprimer sa notification (hard delete, standard Axon). */
    @CommandHandler
    public void handle(NotificationCommand.DeleteNotificationCommand command) {
        requireOwner(command.userId());
        logger.debug("Deleting notification: id={}, userId={}", notificationId, command.userId());
        apply(new NotificationEvent.NotificationDeletedEvent(notificationId, notification.userId(), Instant.now()));
    }

    private void requireOwner(String userId) {
        if (!userId.equals(notification.userId())) {
            throw new NotificationExceptions.NotNotificationOwnerProblem(notificationId, userId);
        }
    }

    /** L'état suivant, à la version de l'événement qui le portera. */
    private static Notification next(Notification.NotificationBuilder builder) {
        return builder.version(nextVersion()).build();
    }

    /** Séquence du prochain événement : la version qu'il porte, quel que soit l'historique. */
    private static long nextVersion() {
        Long current = AggregateLifecycle.getVersion();
        return current == null ? 0 : current + 1;
    }

    // ============================ Event Sourcing ============================

    /** L'état est la notification portée par l'événement ; la suppression marque l'agrégat supprimé. */
    @EventSourcingHandler
    public void on(NotificationEvent event) {
        this.notificationId = event.notificationId();
        if (event instanceof NotificationEvent.NotificationDeletedEvent) {
            AggregateLifecycle.markDeleted();
        } else {
            this.notification = event.notification();
        }
    }
}
