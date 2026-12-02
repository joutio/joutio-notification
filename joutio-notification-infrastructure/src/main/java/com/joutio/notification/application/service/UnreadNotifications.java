package com.joutio.notification.application.service;

import com.joutio.notification.domain.model.UnreadNotificationsResponse;
import com.joutio.notification.domain.port.out.NotificationRepositoryPort;
import com.joutio.notification.domain.port.out.UnreadVersionPort;
import com.joutio.notification.domain.query.NotificationQuery.GetUnreadNotificationsQuery;
import org.axonframework.queryhandling.QueryUpdateEmitter;
import org.springframework.stereotype.Service;

/**
 * La ressource {@code unread-notifications} : le nombre de non-lues d'un joueur, version = compteur incrémenté dans la
 * transaction qui écrit, valeur entière émise au commit.
 */
@Service
public class UnreadNotifications {

    private final NotificationRepositoryPort notifications;
    private final UnreadVersionPort versions;
    private final QueryUpdateEmitter emitter;

    public UnreadNotifications(NotificationRepositoryPort notifications, UnreadVersionPort versions,
                               QueryUpdateEmitter emitter) {
        this.notifications = notifications;
        this.versions = versions;
        this.emitter = emitter;
    }

    public UnreadNotificationsResponse read(String userId) {
        return new UnreadNotificationsResponse(userId, notifications.countUnread(userId), versions.current(userId));
    }

    /** L'inbox du joueur a changé : nouvelle version, puis valeur entière au commit. */
    public void changed(String userId) {
        long version = versions.increment(userId);
        emitter.emit(GetUnreadNotificationsQuery.class, query -> query.userId().equals(userId),
                new UnreadNotificationsResponse(userId, notifications.countUnread(userId), version));
    }

    /** Compte supprimé : la ressource disparaît sans rien émettre. */
    public void deleted(String userId) {
        versions.delete(userId);
    }
}
