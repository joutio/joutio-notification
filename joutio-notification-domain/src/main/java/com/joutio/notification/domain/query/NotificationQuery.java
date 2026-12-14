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
     * Une notification ({@link Notification}, {@code null} si elle n'existe pas ou plus, ou n'est pas à ce joueur), puis sa valeur à chaque changement. Clé de la ressource : {@code <destinataire>:<notification>}.
     */
    record GetNotificationQuery(PlayerIdentifier recipientId, NotificationIdentifier notificationId)
            implements NotificationQuery {
    }

    /** La boîte ({@link NotificationInbox}, vide à la version -1), puis sa valeur à chaque changement. */
    record GetNotificationInboxQuery(PlayerIdentifier recipientId) implements NotificationQuery {
    }

    /** Les préférences ({@link NotificationPreferences}), puis sa valeur à chaque changement. */
    record GetNotificationPreferencesQuery(PlayerIdentifier playerId) implements NotificationQuery {
    }

    /**
     * Surveillance des créations de notification d'un joueur : aucune valeur initiale (le handler renvoie
     * {@code null}), puis chaque {@code NotificationCreatedEvent} du destinataire. Le BFF la relaie vers
     * {@code /topic/notifications/{userId}} pour les toasts.
     */
    record WatchNotificationsQuery(PlayerIdentifier recipientId) implements NotificationQuery {
    }
}
