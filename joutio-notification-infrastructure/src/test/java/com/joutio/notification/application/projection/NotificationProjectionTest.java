package com.joutio.notification.application.projection;

import com.joutio.microservice.core.domain.model.event.EventEnvelope;
import com.joutio.notification.domain.event.NotificationEvent;
import com.joutio.notification.domain.event.NotificationInboxEvent;
import com.joutio.notification.domain.model.Notification;
import com.joutio.notification.domain.model.NotificationInbox;
import com.joutio.notification.domain.model.NotificationType;
import com.joutio.notification.domain.port.out.NotificationInboxRepositoryPort;
import com.joutio.notification.domain.port.out.NotificationRepositoryPort;
import com.joutio.notification.domain.query.NotificationQuery.GetNotificationInboxQuery;
import com.joutio.notification.domain.query.NotificationQuery.GetNotificationQuery;
import org.axonframework.queryhandling.QueryUpdateEmitter;
import org.junit.jupiter.api.Test;
import org.mockito.ArgumentCaptor;

import java.time.Instant;
import java.util.function.Predicate;

import static org.assertj.core.api.Assertions.assertThat;
import static org.mockito.ArgumentMatchers.eq;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.verify;

class NotificationProjectionTest {

    private static final Instant AT = Instant.parse("2026-12-03T10:00:00Z");
    private static final Notification READ = Notification.builder()
            .notificationId("n1").userId("u1").type(NotificationType.FOLLOW).actorId("u2").sourceId("follow-1")
            .readAt(AT).createdAt(AT.minusSeconds(60)).version(1).build();

    private final NotificationRepositoryPort notifications = mock(NotificationRepositoryPort.class);
    private final NotificationInboxRepositoryPort inboxes = mock(NotificationInboxRepositoryPort.class);
    private final QueryUpdateEmitter emitter = mock(QueryUpdateEmitter.class);

    @Test
    @SuppressWarnings("unchecked")
    void writesTheNotificationAndEmitsTheEventOnItsKey() {
        NotificationEvent event = new NotificationEvent.NotificationReadEvent("n1", "u1", AT, READ);

        new NotificationProjection(notifications, emitter).on(event, 1, AT);

        verify(notifications).save(READ);
        ArgumentCaptor<Predicate<GetNotificationQuery>> filter = ArgumentCaptor.forClass(Predicate.class);
        verify(emitter).emit(eq(GetNotificationQuery.class), filter.capture(),
                eq(EventEnvelope.of("u1:n1", 1, AT, event)));
        assertThat(filter.getValue().test(new GetNotificationQuery("u1:n1"))).isTrue();
        assertThat(filter.getValue().test(new GetNotificationQuery("u2:n1"))).isFalse();
    }

    @Test
    @SuppressWarnings("unchecked")
    void aDeletionPurgesTheRowAndStillEmits() {
        NotificationEvent event = new NotificationEvent.NotificationDeletedEvent("n1", "u1", AT);

        new NotificationProjection(notifications, emitter).on(event, 2, AT);

        verify(notifications).deleteById("n1");
        verify(emitter).emit(eq(GetNotificationQuery.class), org.mockito.ArgumentMatchers.any(Predicate.class),
                eq(EventEnvelope.of("u1:n1", 2, AT, event)));
    }

    @Test
    @SuppressWarnings("unchecked")
    void writesTheInboxAndEmitsTheEventToItsOwner() {
        NotificationInbox inbox = new NotificationInbox("u1", 3, 4);
        NotificationInboxEvent event = new NotificationInboxEvent.NotificationInboxChangedEvent("u1", "n1", true,
                inbox, AT);

        new NotificationInboxProjection(inboxes, emitter).on(event, 4, AT);

        verify(inboxes).save(inbox);
        ArgumentCaptor<Predicate<GetNotificationInboxQuery>> filter = ArgumentCaptor.forClass(Predicate.class);
        verify(emitter).emit(eq(GetNotificationInboxQuery.class), filter.capture(),
                eq(EventEnvelope.of("u1", 4, AT, event)));
        assertThat(filter.getValue().test(new GetNotificationInboxQuery("u1"))).isTrue();
        assertThat(filter.getValue().test(new GetNotificationInboxQuery("u2"))).isFalse();
    }
}
