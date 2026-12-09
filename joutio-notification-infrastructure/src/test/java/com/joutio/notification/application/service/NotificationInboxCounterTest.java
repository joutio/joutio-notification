package com.joutio.notification.application.service;

import com.joutio.notification.domain.identifier.PlayerIdentifier;
import com.joutio.notification.domain.port.out.NotificationInboxRepositoryPort;
import com.joutio.notification.domain.port.out.NotificationRepositoryPort;
import com.joutio.notification.domain.query.NotificationInbox;
import org.axonframework.queryhandling.QueryUpdateEmitter;
import org.junit.jupiter.api.Test;

import java.time.Instant;
import java.util.Optional;

import static org.assertj.core.api.Assertions.assertThat;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.never;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;
import static org.mockito.Mockito.verifyNoInteractions;

class NotificationInboxCounterTest {

    private static final Instant AT = Instant.parse("2026-12-03T10:00:00Z");
    private static final PlayerIdentifier BOB = new PlayerIdentifier("bob");

    private final NotificationRepositoryPort notifications = mock(NotificationRepositoryPort.class);
    private final NotificationInboxRepositoryPort inboxes = mock(NotificationInboxRepositoryPort.class);
    private final QueryUpdateEmitter emitter = mock(QueryUpdateEmitter.class);
    private final NotificationInboxCounter counter = new NotificationInboxCounter(notifications, inboxes, emitter);

    @Test
    void aChangedCount_movesToTheNextVersion() {
        when(inboxes.find(BOB)).thenReturn(Optional.empty());
        when(notifications.countUnread(BOB)).thenReturn(1);

        counter.recount(BOB, AT);

        verify(inboxes).save(new NotificationInbox(BOB, 1, 0));
        verify(emitter).emit(any(Class.class), any(java.util.function.Predicate.class), any(Object.class));
    }

    @Test
    void anUnchangedCount_isNeitherSavedNorEmitted() {
        when(inboxes.find(BOB)).thenReturn(Optional.of(new NotificationInbox(BOB, 2, 4)));
        when(notifications.countUnread(BOB)).thenReturn(2);

        counter.recount(BOB, AT);

        verify(inboxes, never()).save(any());
        verifyNoInteractions(emitter);
    }
}
