package com.joutio.notification.domain.model;

import lombok.Builder;
import org.jspecify.annotations.Nullable;

import java.time.Instant;

/**
 * Une notification de l'inbox : l'état de {@code NotificationAggregate}, porté entier par chacun de ses événements et
 * servi tel quel ({@code GetNotificationQuery}, pages de {@code GetNotificationsQuery}). Rien que ses données : l'app
 * compose l'acteur ({@code profile}) et le sujet ({@code topic}) à partir des ids. Les champs optionnels dépendent du
 * {@link NotificationType}.
 *
 * @param actorId   auteur ; jamais posé pour un signalement, qui reste anonyme
 * @param sourceId  salle, signalement, suivi, suspension ou sujet à l'origine de la notification
 * @param gameId    partie d'origine d'une revanche, ou partie créée depuis une salle acceptée
 * @param expiresAt fin de l'action possible (invitation, relance), {@code null} sans échéance
 * @param readAt    lecture, {@code null} tant qu'elle est non lue
 * @param version   séquence de l'événement qui porte cet état
 */
@Builder(toBuilder = true)
public record Notification(
        String notificationId,
        String userId,
        NotificationType type,
        @Nullable String actorId,
        @Nullable String sourceId,
        @Nullable String topicId,
        @Nullable String gameId,
        @Nullable Instant expiresAt,
        @Nullable Instant readAt,
        Instant createdAt,
        long version
) {

    /** Un signalement est anonyme : son acteur n'est jamais gardé. */
    public static @Nullable String visibleActor(NotificationType type, @Nullable String actorId) {
        return type == NotificationType.QUESTION_REPORTED ? null : actorId;
    }
}
