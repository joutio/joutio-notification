package com.joutio.notification.infrastructure.out.persistence.repository;

import com.joutio.notification.infrastructure.out.persistence.entity.NotificationInboxEntity;
import org.springframework.data.jpa.repository.JpaRepository;

public interface NotificationInboxJpaRepository extends JpaRepository<NotificationInboxEntity, String> {
}
