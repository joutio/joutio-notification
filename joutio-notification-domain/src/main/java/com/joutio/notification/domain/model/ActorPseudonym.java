package com.joutio.notification.domain.model;

import com.joutio.notification.domain.exception.NotificationProblems;
import org.jmolecules.ddd.types.ValueObject;

/** Le pseudonyme d'un joueur, copié de player pour le texte du push. Jamais vide. */
public record ActorPseudonym(String value) implements ValueObject {

    public ActorPseudonym {
        if (value == null || value.isBlank()) {
            throw new NotificationProblems.ActorPseudonymEmptyProblem();
        }
    }
}
