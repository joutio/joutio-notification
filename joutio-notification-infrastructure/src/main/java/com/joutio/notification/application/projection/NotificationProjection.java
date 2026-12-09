package com.joutio.notification.application.projection;

import com.joutio.microservice.core.domain.model.event.EventEnvelope;
import com.joutio.notification.application.service.NotificationInboxCounter;
import com.joutio.notification.domain.event.NotificationEvent;
import com.joutio.notification.domain.port.out.NotificationInboxRepositoryPort;
import com.joutio.notification.domain.port.out.NotificationRepositoryPort;
import com.joutio.notification.domain.query.Notification;
import com.joutio.notification.domain.query.NotificationQuery;
import org.axonframework.config.ProcessingGroup;
import org.axonframework.eventhandling.EventHandler;
import org.axonframework.eventhandling.ResetHandler;
import org.axonframework.eventhandling.SequenceNumber;
import org.axonframework.eventhandling.Timestamp;
import org.axonframework.queryhandling.QueryUpdateEmitter;
import org.springframework.stereotype.Component;
import org.springframework.transaction.annotation.Transactional;

import java.time.Instant;

/**
 * Les notifications ({@code notification_entry}) construites depuis leurs faits, version = séquence de l'agrégat ; la
 * suppression purge la ligne. Chaque fait est émis à {@code GetNotificationQuery}, puis la boîte du destinataire est
 * recomptée dans le même groupe ordonné.
 */
@Component
@ProcessingGroup("notification-projection")
public class NotificationProjection {

    private final NotificationRepositoryPort notifications;
    private final NotificationInboxRepositoryPort inboxes;
    private final NotificationInboxCounter inboxCounter;
    private final QueryUpdateEmitter emitter;

    public NotificationProjection(NotificationRepositoryPort notifications,
                                  NotificationInboxRepositoryPort inboxes,
                                  NotificationInboxCounter inboxCounter,
                                  QueryUpdateEmitter emitter) {
        this.notifications = notifications;
        this.inboxes = inboxes;
        this.inboxCounter = inboxCounter;
        this.emitter = emitter;
    }

    @EventHandler
    @Transactional
    public void on(NotificationEvent event, @SequenceNumber long sequence, @Timestamp Instant at) {
        switch (event) {
            case NotificationEvent.NotificationCreatedEvent created ->
                    notifications.save(Notification.created(created, sequence));
            case NotificationEvent.NotificationDeletedEvent deleted ->
                    notifications.delete(deleted.notificationId());
            default -> notifications.find(event.notificationId())
                    .ifPresent(notification -> notifications.save(notification.apply(event, sequence)));
        }
        String key = event.recipientId().value() + ":" + event.notificationId().value();
        emitter.emit(NotificationQuery.GetNotificationQuery.class,
                query -> query.recipientId().equals(event.recipientId())
                        && query.notificationId().equals(event.notificationId()),
                EventEnvelope.of(key, sequence, at, event));
        inboxCounter.recount(event.recipientId(), at);
    }

    @ResetHandler
    @Transactional
    public void reset() {
        notifications.deleteAll();
        inboxes.deleteAll();
    }
}
