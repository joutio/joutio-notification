package com.joutio.notification.application.service;

import com.joutio.microservice.core.domain.model.event.EventEnvelope;
import com.joutio.notification.domain.identifier.PlayerIdentifier;
import com.joutio.notification.domain.port.out.NotificationInboxRepositoryPort;
import com.joutio.notification.domain.port.out.NotificationRepositoryPort;
import com.joutio.notification.domain.query.NotificationInbox;
import com.joutio.notification.domain.query.NotificationInboxEvent;
import com.joutio.notification.domain.query.NotificationQuery;
import org.axonframework.queryhandling.QueryUpdateEmitter;
import org.jmolecules.ddd.annotation.Service;
import org.springframework.stereotype.Component;

import java.time.Instant;

/**
 * Recompte les non-lues d'un destinataire depuis {@code notification_entry} ; un changement passe la boîte à la
 * version suivante et l'émet à sa requête. Appelé dans la transaction qui vient de changer ses notifications.
 */
@Service
@Component
public class NotificationInboxCounter {

    private final NotificationRepositoryPort notifications;
    private final NotificationInboxRepositoryPort inboxes;
    private final QueryUpdateEmitter emitter;

    public NotificationInboxCounter(NotificationRepositoryPort notifications,
                                    NotificationInboxRepositoryPort inboxes,
                                    QueryUpdateEmitter emitter) {
        this.notifications = notifications;
        this.inboxes = inboxes;
        this.emitter = emitter;
    }

    public void recount(PlayerIdentifier recipientId, Instant at) {
        NotificationInbox current = inboxes.find(recipientId)
                .orElseGet(() -> NotificationInbox.empty(recipientId));
        int unread = notifications.countUnread(recipientId);
        if (unread == current.unread()) {
            return;
        }
        NotificationInbox next = current.recounted(unread);
        inboxes.save(next);
        EventEnvelope envelope = EventEnvelope.of(
                recipientId.value(),
                next.version(),
                at,
                new NotificationInboxEvent.NotificationInboxUpdatedEvent(next));
        emitter.emit(NotificationQuery.GetNotificationInboxQuery.class,
                query -> query.recipientId().equals(recipientId),
                envelope);
    }
}
