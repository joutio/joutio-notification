package com.joutio.notification.domain.model;

import org.jspecify.annotations.Nullable;
import org.jmolecules.ddd.types.ValueObject;

/** Réponse du service de push à un envoi ou à une demande de reçu. */
public record PushOutcome(PushOutcomeStatus status, @Nullable String ticket) implements ValueObject {

    public static PushOutcome accepted(String ticket) {
        return new PushOutcome(PushOutcomeStatus.ACCEPTED, ticket);
    }

    public static PushOutcome of(PushOutcomeStatus status) {
        return new PushOutcome(status, null);
    }
}
