package com.joutio.notification.domain.identifier;

import com.joutio.microservice.core.domain.exception.IdentifierProblems;
import org.jmolecules.ddd.types.Identifier;

/** Identifiant des préférences d'un joueur ({@code notification-preference:<joueur>}). Jamais nul ni vide ; sérialisé comme sa valeur, {@link #toString()} sert au routage d'Axon. */
public record NotificationPreferenceIdentifier(String value) implements Identifier {

    public NotificationPreferenceIdentifier {
        IdentifierProblems.requireValue(value, NotificationPreferenceIdentifier.class);
    }

    public static NotificationPreferenceIdentifier of(PlayerIdentifier playerId) {
        return new NotificationPreferenceIdentifier("notification-preference:" + playerId.value());
    }

    @Override
    public String toString() {
        return value;
    }
}
