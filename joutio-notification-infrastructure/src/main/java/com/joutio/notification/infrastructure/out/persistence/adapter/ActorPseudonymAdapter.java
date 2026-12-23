package com.joutio.notification.infrastructure.out.persistence.adapter;

import com.joutio.notification.application.port.out.ActorPseudonymPort;
import com.joutio.notification.domain.identifier.PlayerIdentifier;
import com.joutio.notification.domain.model.ActorPseudonym;
import com.joutio.notification.infrastructure.out.persistence.entity.ActorPseudonymJpaEntity;
import com.joutio.notification.infrastructure.out.persistence.repository.ActorPseudonymJpaRepository;
import org.jmolecules.architecture.hexagonal.SecondaryAdapter;
import org.springframework.stereotype.Component;
import org.springframework.transaction.annotation.Transactional;

import java.util.Optional;

@Component
@SecondaryAdapter
public class ActorPseudonymAdapter implements ActorPseudonymPort {

    private final ActorPseudonymJpaRepository pseudonyms;

    public ActorPseudonymAdapter(ActorPseudonymJpaRepository pseudonyms) {
        this.pseudonyms = pseudonyms;
    }

    @Override
    @Transactional
    public void save(PlayerIdentifier playerId, ActorPseudonym pseudonym) {
        ActorPseudonymJpaEntity entity = new ActorPseudonymJpaEntity();
        entity.setPlayerId(playerId.value());
        entity.setPseudonym(pseudonym.value());
        pseudonyms.save(entity);
    }

    @Override
    @Transactional(readOnly = true)
    public Optional<ActorPseudonym> find(PlayerIdentifier playerId) {
        return pseudonyms.findById(playerId.value()).map(entity -> new ActorPseudonym(entity.getPseudonym()));
    }

    @Override
    @Transactional
    public void delete(PlayerIdentifier playerId) {
        pseudonyms.deleteById(playerId.value());
    }

    @Override
    @Transactional
    public void deleteAll() {
        pseudonyms.deleteAll();
    }
}
