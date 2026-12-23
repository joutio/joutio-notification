package com.joutio.notification.domain.command;

import com.joutio.notification.domain.identifier.GameIdentifier;
import com.joutio.notification.domain.identifier.NotificationIdentifier;
import com.joutio.notification.domain.identifier.NotificationSourceIdentifier;
import com.joutio.notification.domain.identifier.PlayerIdentifier;
import com.joutio.notification.domain.identifier.TopicIdentifier;
import com.joutio.notification.domain.model.ActorSnapshot;
import com.joutio.notification.domain.model.NotificationType;
import com.joutio.notification.domain.model.TopicUnpublishReason;
import org.axonframework.modelling.command.TargetAggregateIdentifier;
import org.jmolecules.architecture.cqrs.Command;
import org.jspecify.annotations.Nullable;

import java.time.Instant;

/** Les notifications d'un joueur. Sans instant : le handler le fixe. */
public sealed interface NotificationCommand {

    /** Crée une notification (ingestion) ; un type anonyme ne porte jamais d'acteur. */
    @Command
    record CreateNotificationCommand(
            @TargetAggregateIdentifier NotificationIdentifier notificationId,
            PlayerIdentifier recipientId,
            NotificationType type,
            @Nullable ActorSnapshot actor,
            NotificationSourceIdentifier sourceId,
            @Nullable TopicIdentifier topicId,
            @Nullable GameIdentifier gameId,
            @Nullable TopicUnpublishReason topicUnpublishReason,
            @Nullable Instant expiresAt
    ) implements NotificationCommand {
    }

    /** Le destinataire lit sa notification. */
    @Command
    record MarkNotificationReadCommand(
            @TargetAggregateIdentifier NotificationIdentifier notificationId,
            PlayerIdentifier requestedBy
    ) implements NotificationCommand {
    }

    /** Le destinataire supprime sa notification ; l'ingestion la supprime pour lui (relance remplacée, salle annulée). */
    @Command
    record DeleteNotificationCommand(
            @TargetAggregateIdentifier NotificationIdentifier notificationId,
            PlayerIdentifier requestedBy
    ) implements NotificationCommand {
    }

    /** L'action de la notification n'est plus possible (ingestion) ; sans effet si son échéance est déjà passée. */
    @Command
    record ExpireNotificationCommand(
            @TargetAggregateIdentifier NotificationIdentifier notificationId
    ) implements NotificationCommand {
    }

    /** Le joueur lit toutes ses notifications non lues : une commande par notification. */
    @Command
    record MarkAllNotificationsReadCommand(
            PlayerIdentifier recipientId
    ) implements NotificationCommand {
    }

    /** Le joueur supprime toutes ses notifications : une commande par notification. */
    @Command
    record DeleteAllNotificationsCommand(
            PlayerIdentifier recipientId
    ) implements NotificationCommand {
    }
}
