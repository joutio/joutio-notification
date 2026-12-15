package com.joutio.notification.domain.model;

import com.joutio.notification.domain.identifier.InstallationIdentifier;
import com.joutio.notification.domain.identifier.PlayerIdentifier;
import org.jmolecules.ddd.types.ValueObject;

import java.time.Instant;

/** Un appareil inscrit au push : l'installation d'un joueur, son jeton, depuis {@code registeredAt}. */
public record PushDevice(
        PlayerIdentifier playerId,
        InstallationIdentifier installationId,
        PushToken token,
        PushPlatform platform,
        Instant registeredAt
) implements ValueObject {

    /** Vrai si ce n'est pas l'installation {@code installationId} du joueur {@code playerId}. */
    public boolean isOther(PlayerIdentifier playerId, InstallationIdentifier installationId) {
        return !this.playerId.equals(playerId) || !this.installationId.equals(installationId);
    }
}
