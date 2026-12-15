package com.joutio.notification.domain.event;

import com.joutio.notification.domain.identifier.InstallationIdentifier;
import com.joutio.notification.domain.identifier.PlayerIdentifier;
import com.joutio.notification.domain.model.PushPlatform;
import com.joutio.notification.domain.model.PushToken;
import org.jmolecules.event.types.DomainEvent;

import java.time.Instant;

/** Les appareils d'un joueur inscrits au push (agrégat des préférences de notification). */
public sealed interface PushDeviceEvent extends DomainEvent {

    PlayerIdentifier playerId();

    InstallationIdentifier installationId();

    record PushDeviceRegisteredEvent(
            PlayerIdentifier playerId,
            InstallationIdentifier installationId,
            PushToken token,
            PushPlatform platform,
            Instant registeredAt
    ) implements PushDeviceEvent {
    }

    record PushDeviceUnregisteredEvent(
            PlayerIdentifier playerId,
            InstallationIdentifier installationId,
            Instant unregisteredAt
    ) implements PushDeviceEvent {
    }
}
