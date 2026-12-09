package com.joutio.notification.infrastructure.out.persistence.repository;

import com.joutio.notification.infrastructure.out.persistence.entity.ActorPseudonymJpaEntity;
import org.springframework.data.jpa.repository.JpaRepository;

public interface ActorPseudonymJpaRepository extends JpaRepository<ActorPseudonymJpaEntity, String> {
}
