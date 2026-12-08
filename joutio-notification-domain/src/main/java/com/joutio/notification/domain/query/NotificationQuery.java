package com.joutio.notification.domain.query;

/** Requêtes du domaine notification. */
public interface NotificationQuery {

    /** Une page de l'inbox ({@link com.joutio.notification.domain.model.NotificationPage}), lue à l'ouverture. */
    record GetNotificationsQuery(String userId, boolean unreadOnly, int page, int size)
            implements NotificationQuery {
    }

    /**
     * Une notification ({@link com.joutio.notification.domain.model.Notification}, {@code null} si elle n'existe pas
     * ou plus, ou n'est pas à ce joueur) de clé {@code <userId>:<notificationId>}, puis chaque
     * {@code NotificationEvent}.
     */
    record GetNotificationQuery(String key) implements NotificationQuery {

        public static String key(String userId, String notificationId) {
            return userId + ":" + notificationId;
        }

        public String userId() {
            int separator = key.indexOf(':');
            return separator < 0 ? key : key.substring(0, separator);
        }

        public String notificationId() {
            int separator = key.indexOf(':');
            return separator < 0 ? "" : key.substring(separator + 1);
        }
    }

    /**
     * La boîte du joueur ({@link com.joutio.notification.domain.model.NotificationInbox}, vide à la version -1 avant
     * toute notification), puis chaque {@code NotificationInboxEvent}.
     */
    record GetNotificationInboxQuery(String userId) implements NotificationQuery {
    }

    record GetNotificationPreferencesQuery(String userId) implements NotificationQuery {
    }
}
