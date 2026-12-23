package com.joutio.notification.application.projection;

import com.joutio.notification.application.port.out.NotificationPreferencesRepositoryPort;
import com.joutio.notification.domain.event.NotificationPreferenceEvent;
import com.joutio.notification.domain.query.NotificationPreferences;
import com.joutio.notification.domain.query.NotificationQuery;
import org.axonframework.config.ProcessingGroup;
import org.axonframework.eventhandling.EventHandler;
import org.axonframework.eventhandling.ResetHandler;
import org.axonframework.eventhandling.SequenceNumber;
import org.axonframework.queryhandling.QueryUpdateEmitter;
import org.springframework.stereotype.Component;
import org.springframework.transaction.annotation.Transactional;

/**
 * Les préférences ({@code notification_preferences}) construites depuis leurs faits, poussées entières à la veille du
 * fil du BFF à chaque changement.
 */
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
    public void on(NotificationPreferenceEvent event, @SequenceNumber long sequence) {
        NotificationPreferences current = preferences.find(event.playerId())
                .orElseGet(() -> NotificationPreferences.initial(event.playerId()));
        NotificationPreferences updated = current.apply(event, sequence);
        preferences.save(updated);
        emitter.emit(NotificationQuery.WatchNotificationPreferencesQuery.class,
                query -> query.playerId().equals(updated.playerId()), updated);
    }

    @ResetHandler
    @Transactional
    public void reset() {
        preferences.deleteAll();
    }
}
