package com.joutio.notification.domain.event;

import com.joutio.notification.domain.identifier.GameIdentifier;
import com.joutio.notification.domain.identifier.NotificationIdentifier;
import com.joutio.notification.domain.identifier.NotificationSourceIdentifier;
import com.joutio.notification.domain.identifier.PlayerIdentifier;
import com.joutio.notification.domain.identifier.TopicIdentifier;
import com.joutio.notification.domain.model.ActorSnapshot;
import com.joutio.notification.domain.model.NotificationType;
import com.joutio.notification.domain.model.TopicUnpublishReason;
import org.jmolecules.event.types.DomainEvent;
import org.jspecify.annotations.Nullable;

import java.time.Instant;

/** Les faits d'une notification, émis à la ressource {@code notification} de son destinataire. */
public sealed interface NotificationEvent extends DomainEvent {

    NotificationIdentifier notificationId();

    PlayerIdentifier recipientId();

    /** Notification créée ; le BFF la pousse (STOMP, Web Push, Expo), le pseudonyme de l'acteur donnant le texte. */
    record NotificationCreatedEvent(
            NotificationIdentifier notificationId,
            PlayerIdentifier recipientId,
            NotificationType type,
            @Nullable ActorSnapshot actor,
            NotificationSourceIdentifier sourceId,
            @Nullable TopicIdentifier topicId,
            @Nullable GameIdentifier gameId,
            @Nullable TopicUnpublishReason topicUnpublishReason,
            @Nullable Instant expiresAt,
            Instant createdAt
    ) implements NotificationEvent {
    }

    record NotificationReadEvent(
            NotificationIdentifier notificationId,
            PlayerIdentifier recipientId,
            Instant readAt
    ) implements NotificationEvent {
    }

    record NotificationUnreadEvent(
            NotificationIdentifier notificationId,
            PlayerIdentifier recipientId,
            Instant unreadAt
    ) implements NotificationEvent {
    }

    /** L'action n'est plus possible (invitation résolue, relance honorée ou close). */
    record NotificationExpiredEvent(
            NotificationIdentifier notificationId,
            PlayerIdentifier recipientId,
            Instant expiredAt
    ) implements NotificationEvent {
    }

    /** La partie créée depuis la salle acceptée (lien vers l'arène après la purge de la salle). */
    record NotificationGameAttachedEvent(
            NotificationIdentifier notificationId,
            PlayerIdentifier recipientId,
            GameIdentifier gameId
    ) implements NotificationEvent {
    }

    /** La notification est supprimée : l'agrégat est marqué supprimé, la projection purge sa ligne. */
    record NotificationDeletedEvent(
            NotificationIdentifier notificationId,
            PlayerIdentifier recipientId,
            Instant deletedAt
    ) implements NotificationEvent {
    }
}
