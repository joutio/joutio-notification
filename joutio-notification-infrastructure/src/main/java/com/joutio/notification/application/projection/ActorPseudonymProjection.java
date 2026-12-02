package com.joutio.notification.application.projection;

import com.joutio.notification.domain.port.out.ActorPseudonymPort;
import com.joutio.player.domain.event.PlayerProfileEvent;
import org.axonframework.config.ProcessingGroup;
import org.axonframework.eventhandling.EventHandler;
import org.springframework.stereotype.Component;

/** Copie locale des pseudonymes (player), lue par l'ingestion pour nommer l'acteur du push. */
@Component
@ProcessingGroup("actor-pseudonym-projection")
public class ActorPseudonymProjection {

    private final ActorPseudonymPort pseudonyms;

    public ActorPseudonymProjection(ActorPseudonymPort pseudonyms) {
        this.pseudonyms = pseudonyms;
    }

    /** Chaque événement du profil porte le pseudonyme courant : écriture idempotente. */
    @EventHandler
    public void on(PlayerProfileEvent event) {
        pseudonyms.save(event.userId(), event.profile().pseudonym());
    }
}
