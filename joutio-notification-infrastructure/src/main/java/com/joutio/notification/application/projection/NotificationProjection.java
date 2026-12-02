package com.joutio.notification.application.projection;

import com.joutio.notification.domain.event.NotificationEvent;
import com.joutio.notification.domain.model.Notification;
import com.joutio.notification.domain.port.out.NotificationRepositoryPort;
import com.joutio.notification.application.service.UnreadNotifications;
import org.axonframework.config.ProcessingGroup;
import org.axonframework.eventhandling.EventHandler;
import org.springframework.stereotype.Component;
import org.springframework.transaction.annotation.Transactional;

/**
 * Projection du read model « inbox ». La date de lecture évolue, et la suppression est un
 * hard delete de la ligne (l'agrégat, lui, est marqué supprimé dans l'event store). Chaque écriture émet la ressource
 * {@code unread-notifications} du destinataire.
 */
@Component
@ProcessingGroup("notification-projection")
public class NotificationProjection {

    private final NotificationRepositoryPort repository;
    private final UnreadNotifications unread;

    public NotificationProjection(NotificationRepositoryPort repository, UnreadNotifications unread) {
        this.repository = repository;
        this.unread = unread;
    }

    @EventHandler
    @Transactional
    public void on(NotificationEvent.NotificationCreatedEvent event) {
        repository.save(Notification.builder()
                .notificationId(event.notificationId())
                .userId(event.userId())
                .type(event.type())
                .actorId(event.actorId())
                .sourceId(event.sourceId())
                .topicId(event.topicId())
                .gameId(event.gameId())
                .expiresAt(event.expiresAt())
                .readAt(null)
                .createdAt(event.createdAt())
                .build());
        unread.changed(event.userId());
    }

    @EventHandler
    @Transactional
    public void on(NotificationEvent.NotificationReadEvent event) {
        repository.findById(event.notificationId()).ifPresent(notification -> {
            repository.save(notification.toBuilder()
                    .readAt(event.readAt())
                    .build());
            unread.changed(notification.userId());
        });
    }

    @EventHandler
    @Transactional
    public void on(NotificationEvent.NotificationUnreadEvent event) {
        repository.findById(event.notificationId()).ifPresent(notification -> {
            repository.save(notification.toBuilder()
                    .readAt(null)
                    .build());
            unread.changed(notification.userId());
        });
    }

    @EventHandler
    @Transactional
    public void on(NotificationEvent.NotificationDeletedEvent event) {
        repository.deleteById(event.notificationId());
        unread.changed(event.userId());
    }
}
