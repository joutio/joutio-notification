package com.joutio.notification.domain.model;

import org.jspecify.annotations.Nullable;

import java.time.Instant;

/**
 * Une notification de l'inbox, telle que le destinataire la lit (page REST et push du BFF). Rien que ses données :
 * l'app compose l'acteur ({@code profile}, {@code player-status}) et le sujet ({@code topic}) à partir des ids. Un
 * signalement reste anonyme : son acteur n'est jamais exposé.
 */
public record NotificationResponse(
        String notificationId,
        NotificationType type,
        @Nullable String actorId,
        @Nullable String sourceId,
        @Nullable String topicId,
        @Nullable String gameId,
        @Nullable Instant expiresAt,
        @Nullable Instant readAt,
        Instant createdAt
) {

    public static NotificationResponse of(Notification notification) {
        return new NotificationResponse(
                notification.notificationId(),
                notification.type(),
                visibleActor(notification.type(), notification.actorId()),
                notification.sourceId(),
                notification.topicId(),
                notification.gameId(),
                notification.expiresAt(),
                notification.readAt(),
                notification.createdAt());
    }

    /** Signalement anonyme : l'acteur n'est jamais exposé, même pour une notification antérieure. */
    public static @Nullable String visibleActor(NotificationType type, @Nullable String actorId) {
        return type == NotificationType.QUESTION_REPORTED ? null : actorId;
    }
}
