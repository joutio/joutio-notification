package com.joutio.notification.domain.port.out;

import java.util.Optional;

/**
 * Port sortant - copie locale des pseudonymes (player), pour nommer l'acteur d'une notification sans lecture distante
 * : seule copie admise au titre de l'ADR 0002 § 5 (sortie serveur sans client).
 */
public interface ActorPseudonymPort {

    void save(String userId, String pseudonym);

    Optional<String> find(String userId);

    void delete(String userId);
}
