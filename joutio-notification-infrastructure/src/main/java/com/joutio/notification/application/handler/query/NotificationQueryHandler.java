package com.joutio.notification.application.handler.query;

import com.joutio.microservice.core.infrastructure.in.api.response.SearchResponse;
import com.joutio.notification.domain.event.NotificationEvent.NotificationCreatedEvent;
import com.joutio.notification.domain.port.out.NotificationInboxRepositoryPort;
import com.joutio.notification.domain.port.out.NotificationPreferencesRepositoryPort;
import com.joutio.notification.domain.port.out.NotificationRepositoryPort;
import com.joutio.notification.domain.query.Notification;
import com.joutio.notification.domain.query.NotificationInbox;
import com.joutio.notification.domain.query.NotificationPreferences;
import com.joutio.notification.domain.query.NotificationQuery;
import org.axonframework.queryhandling.QueryHandler;
import org.jspecify.annotations.Nullable;
import org.springframework.stereotype.Component;

@Component
public class NotificationQueryHandler {

    private final NotificationRepositoryPort notifications;
    private final NotificationInboxRepositoryPort inboxes;
    private final NotificationPreferencesRepositoryPort preferences;

    public NotificationQueryHandler(NotificationRepositoryPort notifications,
                                    NotificationInboxRepositoryPort inboxes,
                                    NotificationPreferencesRepositoryPort preferences) {
        this.notifications = notifications;
        this.inboxes = inboxes;
        this.preferences = preferences;
    }

    @QueryHandler
    public SearchResponse<Notification> handle(NotificationQuery.SearchNotificationsQuery query) {
        return notifications.search(query.recipientId(), query.request());
    }

    /** La notification telle que stockée, seulement pour son destinataire. */
    @QueryHandler
    public @Nullable Notification handle(NotificationQuery.GetNotificationQuery query) {
        return notifications.find(query.notificationId())
                .filter(notification -> notification.recipientId().equals(query.recipientId()))
                .orElse(null);
    }

    @QueryHandler
    public NotificationInbox handle(NotificationQuery.GetNotificationInboxQuery query) {
        return inboxes.find(query.recipientId())
                .orElseGet(() -> NotificationInbox.empty(query.recipientId()));
    }

    @QueryHandler
    public NotificationPreferences handle(NotificationQuery.GetNotificationPreferencesQuery query) {
        return preferences.find(query.playerId())
                .orElseGet(() -> NotificationPreferences.initial(query.playerId()));
    }

    /** Surveillance des créations : aucune valeur initiale, seules les notifications suivantes sont poussées. */
    @QueryHandler
    public @Nullable NotificationCreatedEvent handle(NotificationQuery.WatchNotificationsQuery query) {
        return null;
    }
}
