package com.joutio.notification.domain.identifier;

import com.joutio.microservice.core.domain.exception.IdentifierProblems;
import org.jmolecules.ddd.types.Identifier;

/** Identifiant d'une installation de l'app mobile, tiré au premier lancement. Jamais nul ni vide. */
public record InstallationIdentifier(String value) implements Identifier {

    public InstallationIdentifier {
        IdentifierProblems.requireValue(value, InstallationIdentifier.class);
    }

    @Override
    public String toString() {
        return value;
    }
}
