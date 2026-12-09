package com.joutio.notification.infrastructure.out.messaging.adapter;

import com.joutio.notification.domain.identifier.NotificationIdentifier;
import com.joutio.notification.domain.port.out.NotificationEventStorePort;
import org.axonframework.eventsourcing.eventstore.EventStore;
import org.jmolecules.architecture.hexagonal.SecondaryAdapter;
import org.springframework.stereotype.Component;

@Component
@SecondaryAdapter
public class NotificationEventStoreAdapter implements NotificationEventStorePort {

    private final EventStore eventStore;

    public NotificationEventStoreAdapter(EventStore eventStore) {
        this.eventStore = eventStore;
    }

    @Override
    public boolean exists(NotificationIdentifier notificationId) {
        return eventStore.readEvents(notificationId.value()).hasNext();
    }
}
