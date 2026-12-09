package com.joutio.notification.domain.command;

import com.joutio.notification.domain.identifier.NotificationPreferenceIdentifier;
import com.joutio.notification.domain.identifier.PlayerIdentifier;
import com.joutio.notification.domain.model.NotificationCategory;
import org.axonframework.modelling.command.TargetAggregateIdentifier;
import org.jmolecules.architecture.cqrs.Command;

import java.time.Instant;

/** Les préférences de notification d'un joueur : une commande par changement, par catégorie. */
public sealed interface NotificationPreferenceCommand {

    /** Réactive une catégorie coupée. */
    @Command
    record EnableNotificationCategoryCommand(
            @TargetAggregateIdentifier NotificationPreferenceIdentifier preferenceId,
            PlayerIdentifier playerId,
            NotificationCategory category,
            Instant enabledAt
    ) implements NotificationPreferenceCommand {

        public static EnableNotificationCategoryCommand of(PlayerIdentifier playerId,
                                                           NotificationCategory category,
                                                           Instant enabledAt) {
            return new EnableNotificationCategoryCommand(
                    NotificationPreferenceIdentifier.of(playerId),
                    playerId,
                    category,
                    enabledAt);
        }
    }

    /** Coupe une catégorie ; {@code ACCOUNT} ne se coupe pas. */
    @Command
    record DisableNotificationCategoryCommand(
            @TargetAggregateIdentifier NotificationPreferenceIdentifier preferenceId,
            PlayerIdentifier playerId,
            NotificationCategory category,
            Instant disabledAt
    ) implements NotificationPreferenceCommand {

        public static DisableNotificationCategoryCommand of(PlayerIdentifier playerId,
                                                            NotificationCategory category,
                                                            Instant disabledAt) {
            return new DisableNotificationCategoryCommand(
                    NotificationPreferenceIdentifier.of(playerId),
                    playerId,
                    category,
                    disabledAt);
        }
    }
}
