package com.joutio.notification.domain.identifier;

import com.joutio.microservice.core.domain.exception.IdentifierProblems;
import org.jmolecules.ddd.types.Identifier;
import org.jspecify.annotations.NonNull;

/** Ce qui a provoqué une notification : salle, signalement, suiveur, suspension ou sujet. Jamais nul ni vide ; sérialisé comme sa valeur, {@link #toString()} sert au routage d'Axon. */
public record NotificationSourceIdentifier(String value) implements Identifier {

    public NotificationSourceIdentifier {
        IdentifierProblems.requireValue(value, NotificationSourceIdentifier.class);
    }

    @NonNull
    @Override
    public String toString() {
        return value;
    }
}
