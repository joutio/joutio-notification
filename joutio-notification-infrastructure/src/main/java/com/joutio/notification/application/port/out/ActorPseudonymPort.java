package com.joutio.notification.application.port.out;

import com.joutio.notification.domain.identifier.PlayerIdentifier;
import com.joutio.notification.domain.model.ActorPseudonym;
import org.jmolecules.architecture.hexagonal.SecondaryPort;

import java.util.Optional;

/**
 * Copie locale des pseudonymes (player), pour nommer l'acteur du push sans lecture distante : seule copie d'un autre
 * contexte admise ici (sortie serveur sans client).
 */
@SecondaryPort
public interface ActorPseudonymPort {

    void save(PlayerIdentifier playerId, ActorPseudonym pseudonym);

    Optional<ActorPseudonym> find(PlayerIdentifier playerId);

    void delete(PlayerIdentifier playerId);

    /** Remise à zéro de la projection. */
    void deleteAll();
}
