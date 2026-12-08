package com.joutio.notification.domain.event;

import com.joutio.notification.domain.model.NotificationInbox;

import java.time.Instant;

/** La boîte d'un joueur ({@code NotificationInboxAggregate}) change : l'état entier après le changement, et sa source. */
public sealed interface NotificationInboxEvent {

    String userId();

    NotificationInbox inbox();

    /**
     * @param notificationId la notification comptée ou décomptée
     * @param unread         elle compte désormais parmi les non lues, ou plus
     * @param inbox          la boîte entière après le changement, à la version de cet événement
     */
    record NotificationInboxChangedEvent(
            String userId,
            String notificationId,
            boolean unread,
            NotificationInbox inbox,
            Instant changedAt
    ) implements NotificationInboxEvent {
    }
}
