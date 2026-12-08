package com.joutio.notification.domain.command;

import org.axonframework.modelling.command.TargetAggregateIdentifier;

import java.time.Instant;

/**
 * Ce qui fait la boîte d'un joueur ({@code NotificationInboxAggregate}) : ses notifications non lues. Chaque commande
 * nomme sa notification : la rejouer ne compte rien deux fois.
 */
public sealed interface NotificationInboxCommand {

    String inboxId();

    static String inboxId(String userId) {
        return "inbox:" + userId;
    }

    /** La notification {@code notificationId} du joueur est non lue ({@code unread}), ou ne l'est plus. */
    record CountUnreadNotificationCommand(@TargetAggregateIdentifier String inboxId, String userId,
                                          String notificationId, boolean unread, Instant at)
            implements NotificationInboxCommand {

        public static CountUnreadNotificationCommand of(String userId, String notificationId, boolean unread,
                                                        Instant at) {
            return new CountUnreadNotificationCommand(NotificationInboxCommand.inboxId(userId), userId, notificationId,
                    unread, at);
        }
    }
}
