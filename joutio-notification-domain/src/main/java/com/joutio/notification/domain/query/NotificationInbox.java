package com.joutio.notification.domain.query;

import com.joutio.notification.domain.identifier.PlayerIdentifier;
import org.jmolecules.architecture.cqrs.QueryModel;

/**
 * La boîte d'un joueur ({@code GetNotificationInboxQuery}) : ses notifications non lues, pour la pastille. Recomptée par
 * sa projection ; aucun agrégat, la version est celle de la ligne.
 *
 * @param version version de la ligne ; -1 : rien reçu encore
 */
@QueryModel
public record NotificationInbox(PlayerIdentifier recipientId, int unread, long version) {

    public static NotificationInbox empty(PlayerIdentifier recipientId) {
        return new NotificationInbox(recipientId, 0, -1);
    }

    public NotificationInbox recounted(int count) {
        return new NotificationInbox(recipientId, count, version + 1);
    }
}
