package com.joutio.notification.application.projection;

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
import org.axonframework.queryhandling.QueryUpdateEmitter;
import org.springframework.stereotype.Component;
import org.springframework.transaction.annotation.Transactional;


/**
 * Les notifications ({@code notification_entry}) construites depuis leurs faits, version = séquence de l'agrégat ; la
 * suppression purge la ligne. La notification entière est poussée à {@code GetNotificationQuery} (sa suppression termine la requête), puis la boîte du destinataire est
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
    public void on(NotificationEvent event, @SequenceNumber long sequence) {
        switch (event) {
            case NotificationEvent.NotificationCreatedEvent created -> {
                save(Notification.created(created, sequence));
                emitter.emit(NotificationQuery.WatchNotificationsQuery.class,
                        query -> query.recipientId().equals(created.recipientId()),
                        created);
            }
            case NotificationEvent.NotificationDeletedEvent deleted -> delete(deleted);
            default -> notifications.find(event.notificationId())
                    .ifPresent(notification -> save(notification.apply(event, sequence)));
        }
        inboxCounter.recount(event.recipientId());
    }

    private void save(Notification notification) {
        notifications.save(notification);
        emitter.emit(NotificationQuery.GetNotificationQuery.class,
                query -> query.recipientId().equals(notification.recipientId())
                        && query.notificationId().equals(notification.notificationId()),
                notification);
    }

    private void delete(NotificationEvent.NotificationDeletedEvent deleted) {
        notifications.delete(deleted.notificationId());
        emitter.complete(NotificationQuery.GetNotificationQuery.class,
                query -> query.recipientId().equals(deleted.recipientId())
                        && query.notificationId().equals(deleted.notificationId()));
    }

    @ResetHandler
    @Transactional
    public void reset() {
        notifications.deleteAll();
        inboxes.deleteAll();
    }
}
