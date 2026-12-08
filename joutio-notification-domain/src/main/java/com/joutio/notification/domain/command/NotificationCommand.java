package com.joutio.notification.domain.command;

import com.joutio.notification.domain.model.NotificationCategory;
import com.joutio.notification.domain.model.NotificationType;
import org.axonframework.modelling.command.TargetAggregateIdentifier;

import java.time.Instant;

/**
 * Commandes du domaine notification. La création est déclenchée par l'ingestion des événements
 * de domaine (identifiant déterministe : relecture Kafka idempotente).
 */
public interface NotificationCommand {

    /**
     * Création d'une notification pour un destinataire (commande système). {@code actorPseudonym} vient de la copie
     * locale des pseudonymes (texte du push sans lecture) ; {@code null} sans acteur ou pseudonyme encore inconnu.
     */
    record CreateNotificationCommand(
            @TargetAggregateIdentifier String notificationId,
            String userId,
            NotificationType type,
            String actorId,
            String actorPseudonym,
            String sourceId,
            String topicId,
            String gameId,
            Instant expiresAt
    ) implements NotificationCommand {
    }

    /** Marque une notification comme lue (seul son destinataire y est autorisé). */
    record MarkNotificationReadCommand(
            @TargetAggregateIdentifier String notificationId,
            String userId
    ) implements NotificationCommand {
    }

    /** Repasse une notification en non lue (seul son destinataire y est autorisé). */
    record MarkNotificationUnreadCommand(
            @TargetAggregateIdentifier String notificationId,
            String userId
    ) implements NotificationCommand {
    }

    /** Supprime une notification (hard delete ; seul son destinataire y est autorisé). */
    record DeleteNotificationCommand(
            @TargetAggregateIdentifier String notificationId,
            String userId
    ) implements NotificationCommand {
    }

    /**
     * L'action de la notification n'est plus possible à {@code expiredAt} (commande système de l'ingestion) ; sans
     * effet si elle avait déjà expiré.
     */
    record ExpireNotificationCommand(
            @TargetAggregateIdentifier String notificationId,
            Instant expiredAt
    ) implements NotificationCommand {
    }

    /** Rattache la partie créée depuis la salle acceptée (commande système de l'ingestion). */
    record AttachNotificationGameCommand(
            @TargetAggregateIdentifier String notificationId,
            String gameId
    ) implements NotificationCommand {
    }

    /** Marque toutes les notifications non lues d'un joueur comme lues (fan-out). */
    record MarkAllNotificationsReadCommand(
            String userId
    ) implements NotificationCommand {
    }

    /** Supprime toutes les notifications d'un joueur (hard delete, fan-out). */
    record DeleteAllNotificationsCommand(
            String userId
    ) implements NotificationCommand {
    }

    /** Active/désactive une catégorie de notification pour un joueur. */
    record UpdateNotificationPreferenceCommand(
            @TargetAggregateIdentifier String userId,
            NotificationCategory category,
            boolean enabled
    ) implements NotificationCommand {
    }
}
