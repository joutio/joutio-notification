package com.joutio.notification.domain.aggregate;

import com.joutio.notification.domain.command.NotificationPreferenceCommand;
import com.joutio.notification.domain.event.NotificationPreferenceEvent;
import com.joutio.notification.domain.exception.NotificationProblems;
import com.joutio.notification.domain.identifier.PlayerIdentifier;
import com.joutio.notification.domain.model.NotificationCategory;
import org.axonframework.test.aggregate.AggregateTestFixture;
import org.junit.jupiter.api.Test;

import java.time.Instant;

class NotificationPreferenceAggregateTest {

    private static final PlayerIdentifier PLAYER = new PlayerIdentifier("player-1");
    private static final Instant AT = Instant.parse("2026-12-03T10:00:00Z");

    private final AggregateTestFixture<NotificationPreferenceAggregate> fixture =
            new AggregateTestFixture<>(NotificationPreferenceAggregate.class);

    private static NotificationPreferenceEvent.NotificationCategoryDisabledEvent roomDisabled() {
        return new NotificationPreferenceEvent.NotificationCategoryDisabledEvent(PLAYER, NotificationCategory.ROOM, AT);
    }

    @Test
    void disable_firstTime_createsThePreferences() {
        fixture.givenNoPriorActivity()
                .when(NotificationPreferenceCommand.DisableNotificationCategoryCommand.of(
                        PLAYER,
                        NotificationCategory.ROOM,
                        AT))
                .expectEvents(roomDisabled());
    }

    @Test
    void disable_alreadyDisabled_emitsNothing() {
        fixture.given(roomDisabled())
                .when(NotificationPreferenceCommand.DisableNotificationCategoryCommand.of(
                        PLAYER,
                        NotificationCategory.ROOM,
                        AT))
                .expectNoEvents();
    }

    @Test
    void disable_account_isRefused() {
        fixture.givenNoPriorActivity()
                .when(NotificationPreferenceCommand.DisableNotificationCategoryCommand.of(
                        PLAYER,
                        NotificationCategory.ACCOUNT,
                        AT))
                .expectException(NotificationProblems.MandatoryCategoryProblem.class);
    }

    @Test
    void enable_disabledCategory() {
        fixture.given(roomDisabled())
                .when(NotificationPreferenceCommand.EnableNotificationCategoryCommand.of(
                        PLAYER,
                        NotificationCategory.ROOM,
                        AT))
                .expectEvents(new NotificationPreferenceEvent.NotificationCategoryEnabledEvent(
                        PLAYER,
                        NotificationCategory.ROOM,
                        AT));
    }

    @Test
    void enable_neverDisabled_emitsNothing() {
        fixture.givenNoPriorActivity()
                .when(NotificationPreferenceCommand.EnableNotificationCategoryCommand.of(
                        PLAYER,
                        NotificationCategory.FOLLOW,
                        AT))
                .expectNoEvents();
    }
}
