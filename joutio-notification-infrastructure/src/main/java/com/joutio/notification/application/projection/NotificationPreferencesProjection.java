package com.joutio.notification.application.projection;

import com.joutio.microservice.core.domain.model.event.EventEnvelope;
import com.joutio.notification.domain.event.NotificationPreferenceEvent;
import com.joutio.notification.domain.port.out.NotificationPreferencesRepositoryPort;
import com.joutio.notification.domain.query.NotificationPreferences;
import com.joutio.notification.domain.query.NotificationQuery;
import org.axonframework.config.ProcessingGroup;
import org.axonframework.eventhandling.EventHandler;
import org.axonframework.eventhandling.ResetHandler;
import org.axonframework.eventhandling.SequenceNumber;
import org.axonframework.eventhandling.Timestamp;
import org.axonframework.queryhandling.QueryUpdateEmitter;
import org.springframework.stereotype.Component;
import org.springframework.transaction.annotation.Transactional;

import java.time.Instant;

/** Les préférences ({@code notification_preferences}) construites depuis leurs faits, émis à leur requête. */
@Component
@ProcessingGroup("notification-preferences-projection")
public class NotificationPreferencesProjection {

    private final NotificationPreferencesRepositoryPort preferences;
    private final QueryUpdateEmitter emitter;

    public NotificationPreferencesProjection(NotificationPreferencesRepositoryPort preferences,
                                             QueryUpdateEmitter emitter) {
        this.preferences = preferences;
        this.emitter = emitter;
    }

    @EventHandler
    @Transactional
    public void on(NotificationPreferenceEvent event, @SequenceNumber long sequence, @Timestamp Instant at) {
        NotificationPreferences current = preferences.find(event.playerId())
                .orElseGet(() -> NotificationPreferences.initial(event.playerId()));
        preferences.save(current.apply(event, sequence));
        emitter.emit(NotificationQuery.GetNotificationPreferencesQuery.class,
                query -> query.playerId().equals(event.playerId()),
                EventEnvelope.of(event.playerId().value(), sequence, at, event));
    }

    @ResetHandler
    @Transactional
    public void reset() {
        preferences.deleteAll();
    }
}
