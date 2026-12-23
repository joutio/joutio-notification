package com.joutio.notification.domain.identifier;

import com.joutio.microservice.core.domain.exception.IdentifierProblems;
import com.joutio.notification.domain.model.NotificationType;
import org.jmolecules.ddd.types.Identifier;

import java.nio.charset.StandardCharsets;
import java.time.Instant;
import java.util.UUID;
import org.jspecify.annotations.NonNull;

/**
 * Identifiant d'une notification, tiré de ce qui l'a provoquée : rejouer l'événement source ne crée rien deux fois.
 * Jamais nul ni vide ; sérialisé comme sa valeur, {@link #toString()} sert au routage d'Axon.
 */
public record NotificationIdentifier(String value) implements Identifier {

    public NotificationIdentifier {
        IdentifierProblems.requireValue(value, NotificationIdentifier.class);
    }

    /** Une notification par type, source et destinataire. */
    public static NotificationIdentifier of(NotificationType type,
                                            NotificationSourceIdentifier sourceId,
                                            PlayerIdentifier recipientId) {
        return fromSeed(type + ":" + sourceId.value() + ":" + recipientId.value());
    }

    /** Une notification par occurrence d'une source qui se répète (relance, dépublication). */
    public static NotificationIdentifier of(NotificationType type,
                                            NotificationSourceIdentifier sourceId,
                                            PlayerIdentifier recipientId,
                                            Instant occurredAt) {
        return fromSeed(type + ":" + sourceId.value() + "@" + occurredAt.toEpochMilli() + ":" + recipientId.value());
    }

    private static NotificationIdentifier fromSeed(String seed) {
        UUID uuid = UUID.nameUUIDFromBytes(seed.getBytes(StandardCharsets.UTF_8));
        return new NotificationIdentifier(uuid.toString());
    }

    @NonNull
    @Override
    public String toString() {
        return value;
    }
}
