package com.joutio.notification.application.service;

import com.joutio.notification.domain.model.UnreadNotificationsResponse;
import com.joutio.notification.domain.port.out.NotificationRepositoryPort;
import com.joutio.notification.domain.port.out.UnreadVersionPort;
import com.joutio.notification.domain.query.NotificationQuery.GetUnreadNotificationsQuery;
import org.axonframework.queryhandling.QueryUpdateEmitter;
import org.junit.jupiter.api.Test;
import org.mockito.ArgumentCaptor;

import java.util.function.Predicate;

import static org.assertj.core.api.Assertions.assertThat;
import static org.mockito.ArgumentMatchers.eq;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.verifyNoInteractions;
import static org.mockito.Mockito.when;

class UnreadNotificationsTest {

    private final NotificationRepositoryPort notifications = mock(NotificationRepositoryPort.class);
    private final UnreadVersionPort versions = mock(UnreadVersionPort.class);
    private final QueryUpdateEmitter emitter = mock(QueryUpdateEmitter.class);
    private final UnreadNotifications unread = new UnreadNotifications(notifications, versions, emitter);

    @Test
    void reads_the_count_at_the_current_version() {
        when(notifications.countUnread("u1")).thenReturn(3L);
        when(versions.current("u1")).thenReturn(7L);

        assertThat(unread.read("u1")).isEqualTo(new UnreadNotificationsResponse("u1", 3, 7));
    }

    @Test
    @SuppressWarnings("unchecked")
    void emits_the_whole_count_to_its_owner_at_the_next_version() {
        when(versions.increment("u1")).thenReturn(8L);
        when(notifications.countUnread("u1")).thenReturn(2L);

        unread.changed("u1");

        ArgumentCaptor<Predicate<GetUnreadNotificationsQuery>> filter = ArgumentCaptor.forClass(Predicate.class);
        verify(emitter).emit(eq(GetUnreadNotificationsQuery.class), filter.capture(),
                eq(new UnreadNotificationsResponse("u1", 2, 8)));
        assertThat(filter.getValue().test(new GetUnreadNotificationsQuery("u1"))).isTrue();
        assertThat(filter.getValue().test(new GetUnreadNotificationsQuery("u2"))).isFalse();
    }

    @Test
    void a_deleted_account_emits_nothing() {
        unread.deleted("u1");

        verify(versions).delete("u1");
        verifyNoInteractions(emitter);
    }
}
