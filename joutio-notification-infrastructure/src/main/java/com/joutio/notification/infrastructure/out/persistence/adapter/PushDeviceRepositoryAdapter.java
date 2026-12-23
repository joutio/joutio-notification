package com.joutio.notification.infrastructure.out.persistence.adapter;

import com.joutio.notification.application.port.out.PushDeviceRepositoryPort;
import com.joutio.notification.domain.identifier.InstallationIdentifier;
import com.joutio.notification.domain.identifier.PlayerIdentifier;
import com.joutio.notification.domain.model.PushDevice;
import com.joutio.notification.domain.model.PushPlatform;
import com.joutio.notification.domain.model.PushToken;
import com.joutio.notification.infrastructure.out.persistence.entity.PushDeviceJpaEntity;
import com.joutio.notification.infrastructure.out.persistence.repository.PushDeviceJpaRepository;
import org.jmolecules.architecture.hexagonal.SecondaryAdapter;
import org.springframework.stereotype.Component;
import org.springframework.transaction.annotation.Transactional;

import java.util.List;
import java.util.Optional;

@Component
@SecondaryAdapter
public class PushDeviceRepositoryAdapter implements PushDeviceRepositoryPort {

    private final PushDeviceJpaRepository devices;

    public PushDeviceRepositoryAdapter(PushDeviceJpaRepository devices) {
        this.devices = devices;
    }

    @Override
    @Transactional
    public void save(PushDevice device) {
        PushDeviceJpaEntity entity = new PushDeviceJpaEntity();
        entity.setId(id(device.playerId(), device.installationId()));
        entity.setPlayerId(device.playerId().value());
        entity.setInstallationId(device.installationId().value());
        entity.setToken(device.token().value());
        entity.setPlatform(device.platform().name());
        entity.setRegisteredAt(device.registeredAt());
        devices.save(entity);
    }

    @Override
    @Transactional(readOnly = true)
    public Optional<PushDevice> find(PlayerIdentifier playerId, InstallationIdentifier installationId) {
        return devices.findById(id(playerId, installationId)).map(PushDeviceRepositoryAdapter::toDevice);
    }

    @Override
    @Transactional(readOnly = true)
    public List<PushDevice> findByPlayer(PlayerIdentifier playerId) {
        return devices.findByPlayerId(playerId.value()).stream()
                .map(PushDeviceRepositoryAdapter::toDevice)
                .toList();
    }

    @Override
    @Transactional(readOnly = true)
    public List<PushDevice> findByInstallationOrToken(InstallationIdentifier installationId, PushToken token) {
        return devices.findByInstallationIdOrToken(installationId.value(), token.value()).stream()
                .map(PushDeviceRepositoryAdapter::toDevice)
                .toList();
    }

    @Override
    @Transactional
    public void delete(PlayerIdentifier playerId, InstallationIdentifier installationId) {
        devices.deleteById(id(playerId, installationId));
    }

    @Override
    @Transactional
    public void deleteByPlayer(PlayerIdentifier playerId) {
        devices.deleteByPlayerId(playerId.value());
    }

    @Override
    @Transactional
    public void deleteAll() {
        devices.deleteAllInBatch();
    }

    private static String id(PlayerIdentifier playerId, InstallationIdentifier installationId) {
        return playerId.value() + ":" + installationId.value();
    }

    private static PushDevice toDevice(PushDeviceJpaEntity entity) {
        return new PushDevice(
                new PlayerIdentifier(entity.getPlayerId()),
                new InstallationIdentifier(entity.getInstallationId()),
                new PushToken(entity.getToken()),
                PushPlatform.valueOf(entity.getPlatform()),
                entity.getRegisteredAt());
    }
}
