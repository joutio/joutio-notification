package com.joutio.notification.domain.model;

import com.joutio.notification.domain.identifier.GameIdentifier;
import com.joutio.notification.domain.identifier.InstallationIdentifier;
import com.joutio.notification.domain.identifier.NotificationIdentifier;
import com.joutio.notification.domain.identifier.NotificationSourceIdentifier;
import com.joutio.notification.domain.identifier.PlayerIdentifier;
import com.joutio.notification.domain.identifier.PushDeliveryIdentifier;
import org.jmolecules.ddd.types.ValueObject;
import org.jspecify.annotations.Nullable;

import java.time.Instant;

/**
 * Une notification à livrer sur une installation : envoyée, puis son reçu vérifié par son {@code ticket}.
 *
 * @param attempts essais réservés depuis le dernier changement d'étape (envoi, puis reçu)
 * @param createdAt mise en file ; un appareil inscrit après ne la reçoit pas
 */
public record PushDelivery(
        PushDeliveryIdentifier deliveryId,
        NotificationIdentifier notificationId,
        PlayerIdentifier recipientId,
        InstallationIdentifier installationId,
        PushToken token,
        NotificationType type,
        NotificationSourceIdentifier sourceId,
        @Nullable GameIdentifier gameId,
        Instant expiresAt,
        @Nullable String ticket,
        int attempts,
        Instant createdAt
) implements ValueObject {

    public boolean sent() {
        return ticket != null;
    }

    public boolean expiredAt(Instant now) {
        return !expiresAt.isAfter(now);
    }

    /** La catégorie de préférence dont relève la notification (une revanche porte sa partie). */
    public NotificationCategory category() {
        return type.category(gameId);
    }
}
