package com.joutio.notification.domain.model;

import com.joutio.notification.domain.identifier.InstallationIdentifier;
import org.jmolecules.ddd.types.ValueObject;

import java.util.HashMap;
import java.util.Map;

/** Les appareils inscrits au push d'un joueur : le jeton de chaque installation. */
public record PushDevices(Map<InstallationIdentifier, PushToken> tokens) implements ValueObject {

    public PushDevices {
        tokens = Map.copyOf(tokens);
    }

    public static PushDevices none() {
        return new PushDevices(Map.of());
    }

    /** Vrai si l'installation est déjà inscrite avec ce jeton. */
    public boolean has(InstallationIdentifier installationId, PushToken token) {
        return token.equals(tokens.get(installationId));
    }

    public boolean has(InstallationIdentifier installationId) {
        return tokens.containsKey(installationId);
    }

    public PushDevices with(InstallationIdentifier installationId, PushToken token) {
        Map<InstallationIdentifier, PushToken> next = new HashMap<>(tokens);
        next.put(installationId, token);
        return new PushDevices(next);
    }

    public PushDevices without(InstallationIdentifier installationId) {
        Map<InstallationIdentifier, PushToken> next = new HashMap<>(tokens);
        next.remove(installationId);
        return new PushDevices(next);
    }
}
