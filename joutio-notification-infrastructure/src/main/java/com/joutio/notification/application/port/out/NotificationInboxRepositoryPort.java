package com.joutio.notification.application.port.out;

import com.joutio.notification.domain.identifier.PlayerIdentifier;
import com.joutio.notification.domain.query.NotificationInbox;
import org.jmolecules.architecture.hexagonal.SecondaryPort;

import java.util.Optional;

/** Read model des boîtes ({@code notification_inbox}). */
@SecondaryPort
public interface NotificationInboxRepositoryPort {

    void save(NotificationInbox inbox);

    Optional<NotificationInbox> find(PlayerIdentifier recipientId);

    void delete(PlayerIdentifier recipientId);

    /** Remise à zéro de la projection. */
    void deleteAll();
}
