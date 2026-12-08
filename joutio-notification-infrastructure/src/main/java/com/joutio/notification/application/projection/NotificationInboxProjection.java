package com.joutio.notification.application.projection;

import com.joutio.microservice.core.domain.model.event.EventEnvelope;
import com.joutio.notification.domain.event.NotificationInboxEvent;
import com.joutio.notification.domain.model.NotificationInbox;
import com.joutio.notification.domain.port.out.NotificationInboxRepositoryPort;
import com.joutio.notification.domain.query.NotificationQuery.GetNotificationInboxQuery;
import org.axonframework.config.ProcessingGroup;
import org.axonframework.eventhandling.EventHandler;
import org.axonframework.eventhandling.SequenceNumber;
import org.axonframework.eventhandling.Timestamp;
import org.axonframework.queryhandling.QueryUpdateEmitter;
import org.springframework.stereotype.Component;
import org.springframework.transaction.annotation.Transactional;

import java.time.Instant;

/** Read model des boîtes : le record {@link NotificationInbox}, écrit puis émis à {@link GetNotificationInboxQuery}. */
@Component
@ProcessingGroup("notification-inbox-projection")
public class NotificationInboxProjection {

    private final NotificationInboxRepositoryPort inboxes;
    private final QueryUpdateEmitter emitter;

    public NotificationInboxProjection(NotificationInboxRepositoryPort inboxes, QueryUpdateEmitter emitter) {
        this.inboxes = inboxes;
        this.emitter = emitter;
    }

    @EventHandler
    @Transactional
    public void on(NotificationInboxEvent event, @SequenceNumber long sequence, @Timestamp Instant at) {
        inboxes.save(event.inbox());
        emitter.emit(GetNotificationInboxQuery.class, query -> query.userId().equals(event.userId()),
                EventEnvelope.of(event.userId(), sequence, at, event));
    }
}
