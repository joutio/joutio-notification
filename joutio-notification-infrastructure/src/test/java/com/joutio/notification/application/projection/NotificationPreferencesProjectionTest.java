package com.joutio.notification.application.projection;

import com.joutio.notification.application.port.out.NotificationPreferencesRepositoryPort;
import com.joutio.notification.domain.event.NotificationPreferenceEvent;
import com.joutio.notification.domain.identifier.PlayerIdentifier;
import com.joutio.notification.domain.model.NotificationCategory;
import com.joutio.notification.domain.query.NotificationPreferences;
import com.joutio.notification.domain.query.NotificationQuery;
import org.axonframework.queryhandling.QueryUpdateEmitter;
import org.junit.jupiter.api.Test;
import org.mockito.ArgumentCaptor;

import java.time.Instant;
import java.util.Optional;
import java.util.function.Predicate;

import static org.assertj.core.api.Assertions.assertThat;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.eq;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

class NotificationPreferencesProjectionTest {

    private static final PlayerIdentifier BOB = new PlayerIdentifier("bob");

    private final NotificationPreferencesRepositoryPort preferences = mock(NotificationPreferencesRepositoryPort.class);
    private final QueryUpdateEmitter emitter = mock(QueryUpdateEmitter.class);
    private final NotificationPreferencesProjection projection =
            new NotificationPreferencesProjection(preferences, emitter);

    @Test
    @SuppressWarnings("unchecked")
    void aChange_isStored_thenPushedToTheFeedWatch() {
        when(preferences.find(BOB)).thenReturn(Optional.empty());

        projection.on(new NotificationPreferenceEvent.NotificationCategoryDisabledEvent(
                BOB, NotificationCategory.ROOM, Instant.parse("2026-12-22T10:00:00Z")), 0);

        ArgumentCaptor<NotificationPreferences> saved = ArgumentCaptor.forClass(NotificationPreferences.class);
        verify(preferences).save(saved.capture());
        assertThat(saved.getValue().enabled(NotificationCategory.ROOM)).isFalse();
        verify(emitter).emit(eq(NotificationQuery.WatchNotificationPreferencesQuery.class), any(Predicate.class),
                eq(saved.getValue()));
    }
}
