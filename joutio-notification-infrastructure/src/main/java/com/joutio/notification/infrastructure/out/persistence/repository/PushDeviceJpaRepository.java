package com.joutio.notification.infrastructure.out.persistence.repository;

import com.joutio.notification.infrastructure.out.persistence.entity.PushDeviceJpaEntity;
import org.springframework.data.jpa.repository.JpaRepository;

import java.util.List;

public interface PushDeviceJpaRepository extends JpaRepository<PushDeviceJpaEntity, String> {

    List<PushDeviceJpaEntity> findByPlayerId(String playerId);

    List<PushDeviceJpaEntity> findByInstallationIdOrToken(String installationId, String token);

    void deleteByPlayerId(String playerId);
}
