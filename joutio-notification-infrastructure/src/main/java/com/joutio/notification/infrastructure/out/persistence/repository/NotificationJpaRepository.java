package com.joutio.notification.infrastructure.out.persistence.repository;

import com.joutio.notification.infrastructure.out.persistence.entity.NotificationJpaEntity;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.JpaSpecificationExecutor;

import java.util.List;

public interface NotificationJpaRepository
        extends JpaRepository<NotificationJpaEntity, String>, JpaSpecificationExecutor<NotificationJpaEntity> {

    List<NotificationJpaEntity> findBySourceIdAndType(String sourceId, String type);

    List<NotificationJpaEntity> findByRecipientId(String recipientId);

    List<NotificationJpaEntity> findByRecipientIdAndUnreadTrue(String recipientId);

    List<NotificationJpaEntity> findByActorId(String actorId);

    long countByRecipientIdAndUnreadTrue(String recipientId);

    void deleteByRecipientId(String recipientId);

    void deleteByActorId(String actorId);
}
