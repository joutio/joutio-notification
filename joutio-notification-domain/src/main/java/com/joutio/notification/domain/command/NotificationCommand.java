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

/** Les notifications d'un joueur. Chaque commande porte son instant, préparé par l'appelant. */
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
            @Nullable Instant expiresAt,
            Instant createdAt
    ) implements NotificationCommand {
    }

    /** Le destinataire lit sa notification. */
    @Command
    record MarkNotificationReadCommand(
            @TargetAggregateIdentifier NotificationIdentifier notificationId,
            PlayerIdentifier requestedBy,
            Instant readAt
    ) implements NotificationCommand {
    }

    /** Le destinataire repasse sa notification en non lue. */
    @Command
    record MarkNotificationUnreadCommand(
            @TargetAggregateIdentifier NotificationIdentifier notificationId,
            PlayerIdentifier requestedBy,
            Instant unreadAt
    ) implements NotificationCommand {
    }

    /** Le destinataire supprime sa notification ; l'ingestion la supprime pour lui (relance remplacée, salle annulée). */
    @Command
    record DeleteNotificationCommand(
            @TargetAggregateIdentifier NotificationIdentifier notificationId,
            PlayerIdentifier requestedBy,
            Instant deletedAt
    ) implements NotificationCommand {
    }

    /** L'action de la notification n'est plus possible à {@code expiredAt} (ingestion). */
    @Command
    record ExpireNotificationCommand(
            @TargetAggregateIdentifier NotificationIdentifier notificationId,
            Instant expiredAt
    ) implements NotificationCommand {
    }

    /** Rattache la partie créée depuis la salle acceptée (ingestion). */
    @Command
    record AttachNotificationGameCommand(
            @TargetAggregateIdentifier NotificationIdentifier notificationId,
            GameIdentifier gameId
    ) implements NotificationCommand {
    }

    /** Le joueur lit toutes ses notifications non lues : une commande par notification. */
    @Command
    record MarkAllNotificationsReadCommand(
            PlayerIdentifier recipientId,
            Instant readAt
    ) implements NotificationCommand {
    }

    /** Le joueur supprime toutes ses notifications : une commande par notification. */
    @Command
    record DeleteAllNotificationsCommand(
            PlayerIdentifier recipientId,
            Instant deletedAt
    ) implements NotificationCommand {
    }
}
