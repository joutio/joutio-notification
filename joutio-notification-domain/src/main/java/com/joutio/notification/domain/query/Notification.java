package com.joutio.notification.domain.query;

import com.joutio.notification.domain.event.NotificationEvent;
import com.joutio.notification.domain.identifier.GameIdentifier;
import com.joutio.notification.domain.identifier.NotificationIdentifier;
import com.joutio.notification.domain.identifier.NotificationSourceIdentifier;
import com.joutio.notification.domain.identifier.PlayerIdentifier;
import com.joutio.notification.domain.identifier.TopicIdentifier;
import com.joutio.notification.domain.model.NotificationType;
import com.joutio.notification.domain.model.TopicUnpublishReason;
import org.jmolecules.architecture.cqrs.QueryModel;
import org.jspecify.annotations.Nullable;

import java.time.Instant;

/**
 * Une notification de la boîte ({@code GetNotificationQuery}, {@code SearchNotificationsQuery}), construite par la
 * projection depuis ses faits. Rien que ses données : l'app compose l'acteur ({@code profile}) et le sujet
 * ({@code topic}) par leurs ids. Les champs optionnels dépendent du {@link NotificationType}.
 *
 * @param actorId              auteur, jamais posé pour un type anonyme
 * @param sourceId             salle, signalement, suiveur, suspension ou sujet à l'origine de la notification
 * @param gameId               partie d'origine d'une revanche, ou partie créée depuis une salle acceptée
 * @param topicUnpublishReason motif d'un sujet dépublié
 * @param expiresAt            fin de l'action possible (invitation, relance), {@code null} sans échéance
 * @param readAt               lecture, {@code null} tant qu'elle est non lue
 * @param version              séquence du dernier fait appliqué
 */
@QueryModel
public record Notification(
        NotificationIdentifier notificationId,
        PlayerIdentifier recipientId,
        NotificationType type,
        @Nullable PlayerIdentifier actorId,
        NotificationSourceIdentifier sourceId,
        @Nullable TopicIdentifier topicId,
        @Nullable GameIdentifier gameId,
        @Nullable TopicUnpublishReason topicUnpublishReason,
        @Nullable Instant expiresAt,
        @Nullable Instant readAt,
        Instant createdAt,
        long version
) {

    public static Notification created(NotificationEvent.NotificationCreatedEvent created, long sequence) {
        PlayerIdentifier actorId = null;
        if (created.actor() != null) {
            actorId = created.actor().playerId();
        }
        return new Notification(
                created.notificationId(),
                created.recipientId(),
                created.type(),
                actorId,
                created.sourceId(),
                created.topicId(),
                created.gameId(),
                created.topicUnpublishReason(),
                created.expiresAt(),
                null,
                created.createdAt(),
                sequence);
    }

    public boolean unread() {
        return readAt == null;
    }

    /** La notification après un fait autre que sa création ou sa suppression. */
    public Notification apply(NotificationEvent event, long sequence) {
        return switch (event) {
            case NotificationEvent.NotificationReadEvent read -> withReadAt(read.readAt(), sequence);
            case NotificationEvent.NotificationUnreadEvent unread -> withReadAt(null, sequence);
            case NotificationEvent.NotificationExpiredEvent expired -> new Notification(
                    notificationId,
                    recipientId,
                    type,
                    actorId,
                    sourceId,
                    topicId,
                    gameId,
                    topicUnpublishReason,
                    expired.expiredAt(),
                    readAt,
                    createdAt,
                    sequence);
            case NotificationEvent.NotificationGameAttachedEvent attached -> new Notification(
                    notificationId,
                    recipientId,
                    type,
                    actorId,
                    sourceId,
                    topicId,
                    attached.gameId(),
                    topicUnpublishReason,
                    expiresAt,
                    readAt,
                    createdAt,
                    sequence);
            case NotificationEvent.NotificationCreatedEvent created -> created(created, sequence);
            case NotificationEvent.NotificationDeletedEvent deleted -> this;
        };
    }

    private Notification withReadAt(@Nullable Instant at, long sequence) {
        return new Notification(
                notificationId,
                recipientId,
                type,
                actorId,
                sourceId,
                topicId,
                gameId,
                topicUnpublishReason,
                expiresAt,
                at,
                createdAt,
                sequence);
    }
}
