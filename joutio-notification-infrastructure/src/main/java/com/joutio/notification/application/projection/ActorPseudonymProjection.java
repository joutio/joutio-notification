package com.joutio.notification.application.projection;

import com.joutio.notification.application.port.out.ActorPseudonymPort;
import com.joutio.notification.domain.identifier.PlayerIdentifier;
import com.joutio.notification.domain.model.ActorPseudonym;
import com.joutio.player.domain.event.PlayerProfileEvent;
import org.axonframework.config.ProcessingGroup;
import org.axonframework.eventhandling.EventHandler;
import org.axonframework.eventhandling.ResetHandler;
import org.springframework.stereotype.Component;
import org.springframework.transaction.annotation.Transactional;

/** Copie locale des pseudonymes (player), lue par l'ingestion pour nommer l'acteur du push. */
@Component
@ProcessingGroup("actor-pseudonym-projection")
public class ActorPseudonymProjection {

    private final ActorPseudonymPort pseudonyms;

    public ActorPseudonymProjection(ActorPseudonymPort pseudonyms) {
        this.pseudonyms = pseudonyms;
    }

    @EventHandler
    @Transactional
    public void on(PlayerProfileEvent.PlayerProfileCreatedEvent event) {
        pseudonyms.save(
                new PlayerIdentifier(event.playerId().value()),
                new ActorPseudonym(event.pseudonym().value()));
    }

    @EventHandler
    @Transactional
    public void on(PlayerProfileEvent.PlayerPseudonymUpdatedEvent event) {
        pseudonyms.save(
                new PlayerIdentifier(event.playerId().value()),
                new ActorPseudonym(event.pseudonym().value()));
    }

    @ResetHandler
    @Transactional
    public void reset() {
        pseudonyms.deleteAll();
    }
}
