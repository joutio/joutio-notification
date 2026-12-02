package com.joutio.notification.domain.port.out;

/** Version de la ressource {@code unread-notifications} d'un joueur, incrémentée dans la transaction qui écrit. */
public interface UnreadVersionPort {

    long increment(String userId);

    long current(String userId);

    void delete(String userId);
}
