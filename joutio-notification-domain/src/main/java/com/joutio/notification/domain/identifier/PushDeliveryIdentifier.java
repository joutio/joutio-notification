package com.joutio.notification.domain.identifier;

import com.joutio.microservice.core.domain.exception.IdentifierProblems;
import org.jmolecules.ddd.types.Identifier;
import org.jspecify.annotations.NonNull;

/** Identifiant d'une livraison push : une notification vers une installation, jamais deux fois. */
public record PushDeliveryIdentifier(String value) implements Identifier {

    public PushDeliveryIdentifier {
        IdentifierProblems.requireValue(value, PushDeliveryIdentifier.class);
    }

    public static PushDeliveryIdentifier of(NotificationIdentifier notificationId, InstallationIdentifier installationId) {
        return new PushDeliveryIdentifier(notificationId.value() + ":" + installationId.value());
    }

    @NonNull
    @Override
    public String toString() {
        return value;
    }
}
