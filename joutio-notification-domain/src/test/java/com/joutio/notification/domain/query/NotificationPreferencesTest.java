package com.joutio.notification.domain.query;

import com.joutio.notification.domain.event.NotificationPreferenceEvent;
import com.joutio.notification.domain.identifier.PlayerIdentifier;
import com.joutio.notification.domain.model.NotificationCategory;
import org.junit.jupiter.api.Test;

import java.time.Instant;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;

class NotificationPreferencesTest {

    private static final PlayerIdentifier PLAYER = new PlayerIdentifier("player-1");
    private static final Instant AT = Instant.parse("2026-12-03T10:00:00Z");

    @Test
    void everyCategoryIsEnabledByDefault() {
        NotificationPreferences preferences = NotificationPreferences.initial(PLAYER);

        assertTrue(preferences.enabled(NotificationCategory.ROOM));
        assertEquals(-1, preferences.version());
    }

    @Test
    void followsItsFacts() {
        NotificationPreferences disabled = NotificationPreferences.initial(PLAYER).apply(
                new NotificationPreferenceEvent.NotificationCategoryDisabledEvent(PLAYER, NotificationCategory.ROOM, AT),
                0);
        NotificationPreferences enabled = disabled.apply(
                new NotificationPreferenceEvent.NotificationCategoryEnabledEvent(PLAYER, NotificationCategory.ROOM, AT),
                1);

        assertFalse(disabled.enabled(NotificationCategory.ROOM));
        assertTrue(enabled.enabled(NotificationCategory.ROOM));
        assertEquals(1, enabled.version());
    }
}
