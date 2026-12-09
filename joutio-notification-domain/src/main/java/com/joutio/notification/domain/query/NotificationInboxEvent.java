package com.joutio.notification.domain.query;

/** Événements de lecture de la boîte (ressource {@code notification-inbox}), émis par sa projection. */
public sealed interface NotificationInboxEvent {

    /** La boîte après le changement. */
    record NotificationInboxUpdatedEvent(NotificationInbox inbox) implements NotificationInboxEvent {
    }
}
