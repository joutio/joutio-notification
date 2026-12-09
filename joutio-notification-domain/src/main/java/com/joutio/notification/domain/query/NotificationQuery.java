package com.joutio.notification.domain.query;

import com.joutio.microservice.core.infrastructure.in.api.request.SearchRequest;
import com.joutio.notification.domain.identifier.NotificationIdentifier;
import com.joutio.notification.domain.identifier.PlayerIdentifier;

/** Les lectures de notification. */
public interface NotificationQuery {

    /**
     * Les notifications d'un joueur ({@code SearchResponse<Notification>}), lues à l'ouverture de la boîte ; filtre
     * {@code unread}, tri {@code createdAt} (le plus récent d'abord par défaut). Le destinataire est imposé.
     */
    record SearchNotificationsQuery(PlayerIdentifier recipientId, SearchRequest request) implements NotificationQuery {
    }

    /**
     * Une notification ({@link Notification}, {@code null} si elle n'existe pas ou plus, ou n'est pas à ce joueur),
     * puis chaque {@code NotificationEvent}. Clé de la ressource : {@code <destinataire>:<notification>}.
     */
    record GetNotificationQuery(PlayerIdentifier recipientId, NotificationIdentifier notificationId)
            implements NotificationQuery {
    }

    /** La boîte ({@link NotificationInbox}, vide à la version -1), puis chaque {@code NotificationInboxUpdatedEvent}. */
    record GetNotificationInboxQuery(PlayerIdentifier recipientId) implements NotificationQuery {
    }

    /** Les préférences ({@link NotificationPreferences}), puis chaque {@code NotificationPreferenceEvent}. */
    record GetNotificationPreferencesQuery(PlayerIdentifier playerId) implements NotificationQuery {
    }
}
