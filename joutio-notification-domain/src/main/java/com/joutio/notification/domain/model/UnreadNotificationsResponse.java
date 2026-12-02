package com.joutio.notification.domain.model;

/**
 * Le nombre de notifications non lues d'un joueur en ressource
 * ({@link com.joutio.notification.domain.query.NotificationQuery.GetUnreadNotificationsQuery}, lue par lui seul) :
 * émise entière à chaque notification créée, lue, repassée non lue ou supprimée.
 *
 * @param version compteur de la ressource ({@code unread_notifications_version}), 0 avant toute notification
 */
public record UnreadNotificationsResponse(String userId, long count, long version) {
}
