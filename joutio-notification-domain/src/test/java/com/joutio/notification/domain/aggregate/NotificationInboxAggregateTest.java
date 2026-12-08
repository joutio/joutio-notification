package com.joutio.notification.domain.aggregate;

import com.joutio.notification.domain.command.NotificationInboxCommand.CountUnreadNotificationCommand;
import com.joutio.notification.domain.event.NotificationInboxEvent.NotificationInboxChangedEvent;
import com.joutio.notification.domain.model.NotificationInbox;
import org.axonframework.test.aggregate.AggregateTestFixture;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;

import java.time.Instant;

class NotificationInboxAggregateTest {

    private static final Instant AT = Instant.parse("2026-12-03T10:00:00Z");

    private AggregateTestFixture<NotificationInboxAggregate> fixture;

    @BeforeEach
    void setUp() {
        fixture = new AggregateTestFixture<>(NotificationInboxAggregate.class);
    }

    @Test
    void counts_an_unread_notification_once() {
        fixture.givenNoPriorActivity()
                .when(CountUnreadNotificationCommand.of("u1", "n1", true, AT))
                .expectEvents(new NotificationInboxChangedEvent("u1", "n1", true, new NotificationInbox("u1", 1, 0), AT));
        fixture.given(new NotificationInboxChangedEvent("u1", "n1", true, new NotificationInbox("u1", 1, 0), AT))
                .when(CountUnreadNotificationCommand.of("u1", "n1", true, AT))
                .expectNoEvents();
    }

    @Test
    void uncounts_a_read_notification_at_the_next_version() {
        fixture.given(new NotificationInboxChangedEvent("u1", "n1", true, new NotificationInbox("u1", 1, 0), AT),
                        new NotificationInboxChangedEvent("u1", "n2", true, new NotificationInbox("u1", 2, 1), AT))
                .when(CountUnreadNotificationCommand.of("u1", "n1", false, AT))
                .expectEvents(new NotificationInboxChangedEvent("u1", "n1", false, new NotificationInbox("u1", 1, 2), AT));
    }

    @Test
    void ignores_a_notification_it_never_counted() {
        fixture.givenNoPriorActivity()
                .when(CountUnreadNotificationCommand.of("u1", "n1", false, AT))
                .expectNoEvents();
    }
}
