package com.joutio.notification.domain.event;

import com.joutio.notification.domain.identifier.PlayerIdentifier;
import com.joutio.notification.domain.model.NotificationCategory;
import org.jmolecules.event.types.DomainEvent;

import java.time.Instant;

/** Les préférences de notification d'un joueur. */
public sealed interface NotificationPreferenceEvent extends DomainEvent {

    PlayerIdentifier playerId();

    record NotificationCategoryEnabledEvent(
            PlayerIdentifier playerId,
            NotificationCategory category,
            Instant enabledAt
    ) implements NotificationPreferenceEvent {
    }

    record NotificationCategoryDisabledEvent(
            PlayerIdentifier playerId,
            NotificationCategory category,
            Instant disabledAt
    ) implements NotificationPreferenceEvent {
    }
}
