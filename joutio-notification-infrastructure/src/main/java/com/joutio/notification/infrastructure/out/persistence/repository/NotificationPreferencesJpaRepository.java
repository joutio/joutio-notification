package com.joutio.notification.infrastructure.out.persistence.repository;

import com.joutio.notification.infrastructure.out.persistence.entity.NotificationPreferencesJpaEntity;
import org.springframework.data.jpa.repository.JpaRepository;

public interface NotificationPreferencesJpaRepository extends JpaRepository<NotificationPreferencesJpaEntity, String> {
}
