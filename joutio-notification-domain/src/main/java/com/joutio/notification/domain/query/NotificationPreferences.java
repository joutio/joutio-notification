package com.joutio.notification.domain.query;

import com.joutio.notification.domain.event.NotificationPreferenceEvent;
import com.joutio.notification.domain.identifier.PlayerIdentifier;
import com.joutio.notification.domain.model.DisabledCategories;
import com.joutio.notification.domain.model.NotificationCategory;
import org.jmolecules.architecture.cqrs.QueryModel;

/**
 * Les préférences de notification d'un joueur ({@code GetNotificationPreferencesQuery}) : les catégories coupées,
 * toutes les autres actives. Construites par la projection depuis leurs faits.
 *
 * @param version séquence du dernier fait appliqué (-1 : jamais rien coupé)
 */
@QueryModel
public record NotificationPreferences(PlayerIdentifier playerId, DisabledCategories disabled, long version) {

    public static NotificationPreferences initial(PlayerIdentifier playerId) {
        return new NotificationPreferences(playerId, DisabledCategories.none(), -1);
    }

    public boolean enabled(NotificationCategory category) {
        return !disabled.contains(category);
    }

    public NotificationPreferences apply(NotificationPreferenceEvent event, long sequence) {
        return switch (event) {
            case NotificationPreferenceEvent.NotificationCategoryDisabledEvent off ->
                    new NotificationPreferences(playerId, disabled.with(off.category()), sequence);
            case NotificationPreferenceEvent.NotificationCategoryEnabledEvent on ->
                    new NotificationPreferences(playerId, disabled.without(on.category()), sequence);
        };
    }
}
