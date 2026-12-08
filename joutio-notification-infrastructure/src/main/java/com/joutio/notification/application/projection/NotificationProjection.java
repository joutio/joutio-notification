package com.joutio.notification.application.projection;

import com.joutio.microservice.core.domain.model.event.EventEnvelope;
import com.joutio.notification.domain.event.NotificationEvent;
import com.joutio.notification.domain.model.Notification;
import com.joutio.notification.domain.port.out.NotificationRepositoryPort;
import com.joutio.notification.domain.query.NotificationQuery.GetNotificationQuery;
import org.axonframework.config.ProcessingGroup;
import org.axonframework.eventhandling.EventHandler;
import org.axonframework.eventhandling.SequenceNumber;
import org.axonframework.eventhandling.Timestamp;
import org.axonframework.queryhandling.QueryUpdateEmitter;
import org.springframework.stereotype.Component;
import org.springframework.transaction.annotation.Transactional;

import java.time.Instant;

/**
 * Read model de l'inbox ({@code notification_entry}) : chaque événement porte la {@link Notification} entière, écrite
 * telle quelle (la suppression purge la ligne), puis émis à {@link GetNotificationQuery} en {@link EventEnvelope}.
 */
@Component
@ProcessingGroup("notification-projection")
public class NotificationProjection {

    private final NotificationRepositoryPort repository;
    private final QueryUpdateEmitter emitter;

    public NotificationProjection(NotificationRepositoryPort repository, QueryUpdateEmitter emitter) {
        this.repository = repository;
        this.emitter = emitter;
    }

    @EventHandler
    @Transactional
    public void on(NotificationEvent event, @SequenceNumber long sequence, @Timestamp Instant at) {
        Notification notification = event.notification();
        if (notification == null) {
            repository.deleteById(event.notificationId());
        } else {
            repository.save(notification);
        }
        String key = GetNotificationQuery.key(event.userId(), event.notificationId());
        emitter.emit(GetNotificationQuery.class, query -> query.key().equals(key),
                EventEnvelope.of(key, sequence, at, event));
    }
}
