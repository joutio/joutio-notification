package com.joutio.notification.application.port.out;

import com.joutio.notification.domain.identifier.NotificationIdentifier;
import org.jmolecules.architecture.hexagonal.SecondaryPort;

/** Le flux d'événements des notifications : garde d'idempotence durable, au-delà du read model. */
@SecondaryPort
public interface NotificationEventStorePort {

    /** La notification a déjà au moins un fait, même supprimée. */
    boolean exists(NotificationIdentifier notificationId);
}
