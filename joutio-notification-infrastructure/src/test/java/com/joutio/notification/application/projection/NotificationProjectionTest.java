package com.joutio.notification.application.projection;

import com.joutio.notification.application.service.NotificationInboxCounter;
import com.joutio.notification.domain.event.NotificationEvent;
import com.joutio.notification.domain.identifier.NotificationIdentifier;
import com.joutio.notification.domain.identifier.NotificationSourceIdentifier;
import com.joutio.notification.domain.identifier.PlayerIdentifier;
import com.joutio.notification.domain.model.ActorSnapshot;
import com.joutio.notification.domain.model.NotificationType;
import com.joutio.notification.domain.port.out.NotificationInboxRepositoryPort;
import com.joutio.notification.domain.port.out.NotificationRepositoryPort;
import com.joutio.notification.domain.query.Notification;
import org.axonframework.queryhandling.QueryUpdateEmitter;
import org.junit.jupiter.api.Test;
import org.mockito.ArgumentCaptor;

import java.time.Instant;
import java.util.Optional;

import static org.assertj.core.api.Assertions.assertThat;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.never;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;
import static org.mockito.ArgumentMatchers.anyLong;
import static org.mockito.ArgumentMatchers.eq;

class NotificationProjectionTest {

    private static final Instant AT = Instant.parse("2026-12-03T10:00:00Z");
    private static final PlayerIdentifier BOB = new PlayerIdentifier("bob");
    private static final PlayerIdentifier ALICE = new PlayerIdentifier("alice");
    private static final NotificationIdentifier ID = new NotificationIdentifier("n1");

    private final NotificationRepositoryPort notifications = mock(NotificationRepositoryPort.class);
    private final NotificationInboxRepositoryPort inboxes = mock(NotificationInboxRepositoryPort.class);
    private final NotificationInboxCounter counter = mock(NotificationInboxCounter.class);
    private final QueryUpdateEmitter emitter = mock(QueryUpdateEmitter.class);
    private final NotificationProjection projection = new NotificationProjection(notifications, inboxes, counter, emitter);

    @Test
    void created_isStoredWithoutThePseudonym_andTheInboxRecounted() {
        projection.on(new NotificationEvent.NotificationCreatedEvent(
                ID,
                BOB,
                NotificationType.FOLLOW,
                new ActorSnapshot(ALICE, null),
                new NotificationSourceIdentifier("alice"),
                null,
                null,
                null,
                null,
                AT), 0);

        ArgumentCaptor<Notification> saved = ArgumentCaptor.forClass(Notification.class);
        verify(notifications).save(saved.capture());
        assertThat(saved.getValue().actorId()).isEqualTo(ALICE);
        assertThat(saved.getValue().unread()).isTrue();
        verify(emitter).emit(eq(com.joutio.notification.domain.query.NotificationQuery.GetNotificationQuery.class),
                any(java.util.function.Predicate.class), any(Object.class));
        verify(counter).recount(BOB);
    }

    @Test
    void read_appliesToTheStoredNotification() {
        when(notifications.find(ID)).thenReturn(Optional.of(new Notification(
                new NotificationIdentifier("n1"),
                BOB,
                NotificationType.FOLLOW,
                ALICE,
                new NotificationSourceIdentifier("alice"),
                null,
                null,
                null,
                null,
                null,
                AT,
                0)));

        projection.on(new NotificationEvent.NotificationReadEvent(ID, BOB, AT), 1);

        ArgumentCaptor<Notification> saved = ArgumentCaptor.forClass(Notification.class);
        verify(notifications).save(saved.capture());
        assertThat(saved.getValue().readAt()).isEqualTo(AT);
        assertThat(saved.getValue().version()).isEqualTo(1);
        verify(counter).recount(BOB);
    }

    @Test
    void deleted_purgesTheRow() {
        projection.on(new NotificationEvent.NotificationDeletedEvent(ID, BOB, AT), 2);

        verify(notifications).delete(ID);
        verify(notifications, never()).save(any());
        verify(emitter).complete(eq(com.joutio.notification.domain.query.NotificationQuery.GetNotificationQuery.class),
                any(java.util.function.Predicate.class));
        verify(counter).recount(BOB);
    }
}
