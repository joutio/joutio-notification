package com.joutio.notification.application.port.out;

import com.joutio.notification.domain.identifier.PlayerIdentifier;
import com.joutio.notification.domain.query.NotificationPreferences;
import org.jmolecules.architecture.hexagonal.SecondaryPort;

import java.util.Optional;

/** Read model des préférences ({@code notification_preferences}). */
@SecondaryPort
public interface NotificationPreferencesRepositoryPort {

    void save(NotificationPreferences preferences);

    Optional<NotificationPreferences> find(PlayerIdentifier playerId);

    void delete(PlayerIdentifier playerId);

    /** Remise à zéro de la projection. */
    void deleteAll();
}
