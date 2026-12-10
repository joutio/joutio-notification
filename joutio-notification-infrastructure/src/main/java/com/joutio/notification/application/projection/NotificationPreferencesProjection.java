package com.joutio.notification.application.projection;

import com.joutio.notification.domain.event.NotificationPreferenceEvent;
import com.joutio.notification.domain.port.out.NotificationPreferencesRepositoryPort;
import com.joutio.notification.domain.query.NotificationPreferences;
import org.axonframework.config.ProcessingGroup;
import org.axonframework.eventhandling.EventHandler;
import org.axonframework.eventhandling.ResetHandler;
import org.axonframework.eventhandling.SequenceNumber;
import org.springframework.stereotype.Component;
import org.springframework.transaction.annotation.Transactional;


/** Les préférences ({@code notification_preferences}) construites depuis leurs faits. */
@Component
@ProcessingGroup("notification-preferences-projection")
public class NotificationPreferencesProjection {

    private final NotificationPreferencesRepositoryPort preferences;

    public NotificationPreferencesProjection(NotificationPreferencesRepositoryPort preferences) {
        this.preferences = preferences;
    }

    @EventHandler
    @Transactional
    public void on(NotificationPreferenceEvent event, @SequenceNumber long sequence) {
        NotificationPreferences current = preferences.find(event.playerId())
                .orElseGet(() -> NotificationPreferences.initial(event.playerId()));
        preferences.save(current.apply(event, sequence));
    }

    @ResetHandler
    @Transactional
    public void reset() {
        preferences.deleteAll();
    }
}
