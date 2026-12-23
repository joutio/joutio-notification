package com.joutio.notification.application.port.out;

import com.joutio.notification.domain.identifier.InstallationIdentifier;
import com.joutio.notification.domain.identifier.PlayerIdentifier;
import com.joutio.notification.domain.model.PushDevice;
import com.joutio.notification.domain.model.PushToken;
import org.jmolecules.architecture.hexagonal.SecondaryPort;

import java.util.List;
import java.util.Optional;

/** Read model des appareils inscrits au push ({@code push_device}). */
@SecondaryPort
public interface PushDeviceRepositoryPort {

    void save(PushDevice device);

    Optional<PushDevice> find(PlayerIdentifier playerId, InstallationIdentifier installationId);

    List<PushDevice> findByPlayer(PlayerIdentifier playerId);

    /** Les appareils inscrits sous cette installation ou avec ce jeton, quel que soit le joueur. */
    List<PushDevice> findByInstallationOrToken(InstallationIdentifier installationId, PushToken token);

    void delete(PlayerIdentifier playerId, InstallationIdentifier installationId);

    void deleteByPlayer(PlayerIdentifier playerId);

    /** Remise à zéro de la projection. */
    void deleteAll();
}
