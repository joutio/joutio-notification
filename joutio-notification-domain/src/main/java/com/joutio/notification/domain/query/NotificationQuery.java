package com.joutio.notification.domain.query;

import com.joutio.notification.domain.model.NotificationPage;
import com.joutio.notification.domain.model.NotificationPreference;

import java.util.List;

/** Requêtes du domaine notification. */
public interface NotificationQuery {

    /** Une page de l'inbox ({@link com.joutio.notification.domain.model.NotificationPageResponse}). */
    record GetNotificationsQuery(String userId, boolean unreadOnly, int page, int size)
            implements NotificationQuery {
    }

    /**
     * Le nombre de non-lues ({@link com.joutio.notification.domain.model.UnreadNotificationsResponse}), puis sa valeur
     * entière à chaque changement.
     */
    record GetUnreadNotificationsQuery(String userId) implements NotificationQuery {
    }

    record GetNotificationPreferencesQuery(String userId) implements NotificationQuery {
    }
}
