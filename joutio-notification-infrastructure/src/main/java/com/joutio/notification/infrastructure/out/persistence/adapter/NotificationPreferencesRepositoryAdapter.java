package com.joutio.notification.infrastructure.out.persistence.adapter;

import com.joutio.notification.application.port.out.NotificationPreferencesRepositoryPort;
import com.joutio.notification.domain.identifier.PlayerIdentifier;
import com.joutio.notification.domain.model.DisabledCategories;
import com.joutio.notification.domain.model.NotificationCategory;
import com.joutio.notification.domain.query.NotificationPreferences;
import com.joutio.notification.infrastructure.out.persistence.entity.NotificationPreferencesJpaEntity;
import com.joutio.notification.infrastructure.out.persistence.repository.NotificationPreferencesJpaRepository;
import org.jmolecules.architecture.hexagonal.SecondaryAdapter;
import org.springframework.stereotype.Component;
import org.springframework.transaction.annotation.Transactional;

import java.util.ArrayList;
import java.util.EnumSet;
import java.util.List;
import java.util.Optional;
import java.util.Set;

@Component
@SecondaryAdapter
public class NotificationPreferencesRepositoryAdapter implements NotificationPreferencesRepositoryPort {

    private final NotificationPreferencesJpaRepository preferences;

    public NotificationPreferencesRepositoryAdapter(NotificationPreferencesJpaRepository preferences) {
        this.preferences = preferences;
    }

    @Override
    @Transactional
    public void save(NotificationPreferences saved) {
        List<String> disabled = new ArrayList<>();
        for (NotificationCategory category : saved.disabled().categories()) {
            disabled.add(category.name());
        }
        NotificationPreferencesJpaEntity entity = new NotificationPreferencesJpaEntity();
        entity.setPlayerId(saved.playerId().value());
        entity.setDisabled(disabled);
        entity.setVersion(saved.version());
        preferences.save(entity);
    }

    @Override
    @Transactional(readOnly = true)
    public Optional<NotificationPreferences> find(PlayerIdentifier playerId) {
        return preferences.findById(playerId.value()).map(NotificationPreferencesRepositoryAdapter::toPreferences);
    }

    @Override
    @Transactional
    public void delete(PlayerIdentifier playerId) {
        preferences.deleteById(playerId.value());
    }

    @Override
    @Transactional
    public void deleteAll() {
        preferences.deleteAll();
    }

    private static NotificationPreferences toPreferences(NotificationPreferencesJpaEntity entity) {
        Set<NotificationCategory> disabled = EnumSet.noneOf(NotificationCategory.class);
        for (String category : entity.getDisabled()) {
            disabled.add(NotificationCategory.valueOf(category));
        }
        return new NotificationPreferences(
                new PlayerIdentifier(entity.getPlayerId()),
                new DisabledCategories(disabled),
                entity.getVersion());
    }
}
