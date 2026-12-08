package com.joutio.notification.domain.event;

import com.joutio.notification.domain.model.Notification;
import com.joutio.notification.domain.model.NotificationType;
import org.jspecify.annotations.Nullable;

import java.time.Instant;

/**
 * Les événements d'une notification ({@code NotificationAggregate}), émis tels quels à la ressource
 * {@code notification} ({@code <userId>:<notificationId>}). Chacun porte ce qu'il change et {@link #notification()} :
 * la notification entière après le changement, à la version de son événement.
 */
public sealed interface NotificationEvent {

    String notificationId();

    /** Destinataire. */
    String userId();

    /** La notification entière après le changement ; {@code null} une fois supprimée. */
    @Nullable Notification notification();

    /**
     * Notification créée. Le BFF la pousse (STOMP, Web Push, Expo) depuis ses champs à plat ;
     * {@code actorPseudonym} lui donne le texte du push sans lecture ({@code null} sans acteur ou pseudonyme inconnu).
     */
    record NotificationCreatedEvent(
            String notificationId,
            String userId,
            NotificationType type,
            @Nullable String actorId,
            @Nullable String actorPseudonym,
            @Nullable String sourceId,
            @Nullable String topicId,
            @Nullable String gameId,
            @Nullable Instant expiresAt,
            Instant createdAt,
            Notification notification
    ) implements NotificationEvent {
    }

    record NotificationReadEvent(
            String notificationId,
            String userId,
            Instant readAt,
            Notification notification
    ) implements NotificationEvent {
    }

    /** La notification repasse en non lue (swipe inversé / menu desktop) : la date de lecture est effacée. */
    record NotificationUnreadEvent(
            String notificationId,
            String userId,
            Instant unreadAt,
            Notification notification
    ) implements NotificationEvent {
    }

    /** L'action n'est plus possible (invitation résolue, relance honorée ou close) : {@code expiresAt} avancé. */
    record NotificationExpiredEvent(
            String notificationId,
            String userId,
            Instant expiredAt,
            Notification notification
    ) implements NotificationEvent {
    }

    /** La partie créée depuis la salle acceptée est rattachée (lien vers l'arène après la purge de la salle). */
    record NotificationGameAttachedEvent(
            String notificationId,
            String userId,
            String gameId,
            Notification notification
    ) implements NotificationEvent {
    }

    /**
     * La notification est supprimée par son destinataire : le read model est purgé et l'agrégat marqué supprimé
     * ({@code AggregateLifecycle.markDeleted()}) ; l'event store conserve l'historique.
     */
    record NotificationDeletedEvent(
            String notificationId,
            String userId,
            Instant deletedAt
    ) implements NotificationEvent {

        /** Plus rien : la ressource n'existe plus. */
        @Override
        public @Nullable Notification notification() {
            return null;
        }
    }
}
