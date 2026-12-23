package com.joutio.notification.domain.query;

import com.joutio.microservice.core.infrastructure.in.api.request.SearchRequest;
import com.joutio.notification.domain.identifier.PlayerIdentifier;

/** Les lectures de notification. */
public interface NotificationQuery {

    /**
     * Les notifications d'un joueur ({@code SearchResponse<Notification>}), lues à l'ouverture de la boîte ; filtre
     * {@code unread}, tri {@code createdAt} (le plus récent d'abord par défaut). Le destinataire est imposé.
     */
    record SearchNotificationsQuery(PlayerIdentifier recipientId, SearchRequest request) implements NotificationQuery {
    }

    /** La boîte ({@link NotificationInbox}, vide à la version -1), puis sa valeur à chaque changement. */
    record GetNotificationInboxQuery(PlayerIdentifier recipientId) implements NotificationQuery {
    }

    /** Les préférences ({@link NotificationPreferences}), puis sa valeur à chaque changement. */
    record GetNotificationPreferencesQuery(PlayerIdentifier playerId) implements NotificationQuery {
    }

    /**
     * Veille des préférences d'un joueur, pour le fil du BFF : aucune valeur initiale (le handler renvoie
     * {@code null}), puis ses {@link NotificationPreferences} à chaque changement.
     */
    record WatchNotificationPreferencesQuery(PlayerIdentifier playerId) implements NotificationQuery {
    }

    /**
     * Surveillance des créations de notification d'un joueur : aucune valeur initiale (le handler renvoie
     * {@code null}), puis chaque {@code NotificationCreatedEvent} du destinataire. Le BFF pousse la notification assemblée sur
     * {@code /user/queue/notifications} pour les toasts.
     */
    record WatchNotificationsQuery(PlayerIdentifier recipientId) implements NotificationQuery {
    }
}
