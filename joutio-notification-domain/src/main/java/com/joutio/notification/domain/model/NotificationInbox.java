package com.joutio.notification.domain.model;

/**
 * La boîte d'un joueur ({@code NotificationInboxAggregate}) : le nombre de ses notifications non lues, pour la
 * pastille. Servie telle quelle ({@code GetNotificationInboxQuery}, lue par lui seul).
 *
 * @param unread  notifications non lues
 * @param version séquence de l'événement qui porte cet état ; -1 : boîte vide, aucun événement encore
 */
public record NotificationInbox(String userId, int unread, long version) {

    /** La boîte d'un joueur qui n'a encore rien reçu, avant tout événement. */
    public static NotificationInbox empty(String userId) {
        return new NotificationInbox(userId, 0, -1);
    }
}
