package com.joutio.notification.domain.aggregate;

import com.joutio.axon.test.JoutioAxonMatchers;
import com.joutio.notification.domain.command.NotificationCommand;
import com.joutio.notification.domain.event.NotificationEvent;
import com.joutio.notification.domain.exception.NotificationExceptions;
import com.joutio.notification.domain.model.Notification;
import com.joutio.notification.domain.model.NotificationType;
import org.axonframework.test.aggregate.AggregateTestFixture;
import org.junit.jupiter.api.Test;

import java.time.Instant;

class NotificationAggregateTest {

    private static final String NOTIFICATION_ID = "notif-1";
    private static final String USER = "user-1";
    private static final Instant CREATED_AT = Instant.parse("2026-12-03T10:00:00Z");
    private static final Instant EXPIRES_AT = Instant.parse("2026-12-03T10:45:00Z");

    private final AggregateTestFixture<NotificationAggregate> fixture =
            new AggregateTestFixture<>(NotificationAggregate.class);

    @Test
    void create_appliesCreatedEvent_withTheWholeNotificationAtVersionZero() {
        fixture.givenNoPriorActivity()
                .when(new NotificationCommand.CreateNotificationCommand(
                        NOTIFICATION_ID, USER, NotificationType.FOLLOW, "follower-1",
                        "Bob", "follow-1", null, null, null))
                .expectEventsMatching(JoutioAxonMatchers.singlePayloadMatching(
                        NotificationEvent.NotificationCreatedEvent.class,
                        e -> {
                            NotificationEvent.NotificationCreatedEvent created =
                                    (NotificationEvent.NotificationCreatedEvent) e;
                            Notification notification = created.notification();
                            return USER.equals(created.userId())
                                    && created.type() == NotificationType.FOLLOW
                                    && "Bob".equals(created.actorPseudonym())
                                    && notification.version() == 0
                                    && "follower-1".equals(notification.actorId())
                                    && notification.readAt() == null
                                    && notification.createdAt().equals(created.createdAt());
                        }));
    }

    @Test
    void create_aReport_keepsNoActor() {
        fixture.givenNoPriorActivity()
                .when(new NotificationCommand.CreateNotificationCommand(
                        NOTIFICATION_ID, USER, NotificationType.QUESTION_REPORTED, "reporter-1",
                        "Eve", "report-1", "topic-1", null, null))
                .expectEventsMatching(JoutioAxonMatchers.singlePayloadMatching(
                        NotificationEvent.NotificationCreatedEvent.class,
                        e -> {
                            NotificationEvent.NotificationCreatedEvent created =
                                    (NotificationEvent.NotificationCreatedEvent) e;
                            return created.actorId() == null && created.actorPseudonym() == null
                                    && created.notification().actorId() == null;
                        }));
    }

    @Test
    void create_withoutRecipient_isRejected() {
        fixture.givenNoPriorActivity()
                .when(new NotificationCommand.CreateNotificationCommand(
                        NOTIFICATION_ID, " ", NotificationType.FOLLOW, "follower-1",
                        "Bob", "follow-1", null, null, null))
                .expectException(NotificationExceptions.MissingRecipientProblem.class);
    }

    @Test
    void markRead_byOwner_carriesTheReadNotificationAtTheNextVersion() {
        fixture.given(created())
                .when(new NotificationCommand.MarkNotificationReadCommand(NOTIFICATION_ID, USER))
                .expectEventsMatching(JoutioAxonMatchers.singlePayloadMatching(
                        NotificationEvent.NotificationReadEvent.class,
                        e -> {
                            NotificationEvent.NotificationReadEvent read = (NotificationEvent.NotificationReadEvent) e;
                            return USER.equals(read.userId())
                                    && read.notification().equals(notification()
                                    .readAt(read.readAt()).version(1).build());
                        }));
    }

    @Test
    void markRead_byOther_isRejected() {
        fixture.given(created())
                .when(new NotificationCommand.MarkNotificationReadCommand(NOTIFICATION_ID, "user-2"))
                .expectException(NotificationExceptions.NotNotificationOwnerProblem.class);
    }

    @Test
    void markRead_isIdempotent() {
        fixture.given(created(), read())
                .when(new NotificationCommand.MarkNotificationReadCommand(NOTIFICATION_ID, USER))
                .expectNoEvents();
    }

    @Test
    void markUnread_afterARead_carriesTheUnreadNotificationAtItsSequence() {
        fixture.given(created(), read())
                .when(new NotificationCommand.MarkNotificationUnreadCommand(NOTIFICATION_ID, USER))
                .expectEventsMatching(JoutioAxonMatchers.singlePayloadMatching(
                        NotificationEvent.NotificationUnreadEvent.class,
                        e -> ((NotificationEvent.NotificationUnreadEvent) e).notification()
                                .equals(notification().version(2).build())));
    }

    @Test
    void markUnread_byOther_isRejected() {
        fixture.given(created(), read())
                .when(new NotificationCommand.MarkNotificationUnreadCommand(NOTIFICATION_ID, "user-2"))
                .expectException(NotificationExceptions.NotNotificationOwnerProblem.class);
    }

    @Test
    void markUnread_isIdempotent() {
        fixture.given(created())
                .when(new NotificationCommand.MarkNotificationUnreadCommand(NOTIFICATION_ID, USER))
                .expectNoEvents();
    }

    @Test
    void expire_movesTheDeadlineForward_once() {
        Instant at = EXPIRES_AT.minusSeconds(600);
        fixture.given(created())
                .when(new NotificationCommand.ExpireNotificationCommand(NOTIFICATION_ID, at))
                .expectEvents(new NotificationEvent.NotificationExpiredEvent(NOTIFICATION_ID, USER, at,
                        notification().expiresAt(at).version(1).build()));
        fixture.given(created(), new NotificationEvent.NotificationExpiredEvent(NOTIFICATION_ID, USER, at,
                        notification().expiresAt(at).version(1).build()))
                .when(new NotificationCommand.ExpireNotificationCommand(NOTIFICATION_ID, EXPIRES_AT))
                .expectNoEvents();
    }

    @Test
    void attachGame_isIdempotent() {
        fixture.given(created())
                .when(new NotificationCommand.AttachNotificationGameCommand(NOTIFICATION_ID, "game-1"))
                .expectEvents(new NotificationEvent.NotificationGameAttachedEvent(NOTIFICATION_ID, USER, "game-1",
                        notification().gameId("game-1").version(1).build()));
        fixture.given(created(), new NotificationEvent.NotificationGameAttachedEvent(NOTIFICATION_ID, USER, "game-1",
                        notification().gameId("game-1").version(1).build()))
                .when(new NotificationCommand.AttachNotificationGameCommand(NOTIFICATION_ID, "game-1"))
                .expectNoEvents();
    }

    @Test
    void delete_byOwner_appliesDeletedEventAndMarksAggregateDeleted() {
        fixture.given(created())
                .when(new NotificationCommand.DeleteNotificationCommand(NOTIFICATION_ID, USER))
                .expectEventsMatching(JoutioAxonMatchers.singlePayloadMatching(
                        NotificationEvent.NotificationDeletedEvent.class,
                        e -> NOTIFICATION_ID.equals(((NotificationEvent.NotificationDeletedEvent) e).notificationId())
                                && ((NotificationEvent.NotificationDeletedEvent) e).notification() == null))
                .expectMarkedDeleted();
    }

    @Test
    void delete_byOther_isRejected() {
        fixture.given(created())
                .when(new NotificationCommand.DeleteNotificationCommand(NOTIFICATION_ID, "user-2"))
                .expectException(NotificationExceptions.NotNotificationOwnerProblem.class);
    }

    private static Notification.NotificationBuilder notification() {
        return Notification.builder()
                .notificationId(NOTIFICATION_ID)
                .userId(USER)
                .type(NotificationType.CHALLENGE_RECEIVED)
                .actorId("challenger-1")
                .sourceId("room-1")
                .topicId("topic-1")
                .expiresAt(EXPIRES_AT)
                .createdAt(CREATED_AT);
    }

    private static NotificationEvent.NotificationCreatedEvent created() {
        return new NotificationEvent.NotificationCreatedEvent(
                NOTIFICATION_ID, USER, NotificationType.CHALLENGE_RECEIVED, "challenger-1",
                "Bob", "room-1", "topic-1", null, EXPIRES_AT, CREATED_AT, notification().build());
    }

    private static NotificationEvent.NotificationReadEvent read() {
        Instant readAt = CREATED_AT.plusSeconds(60);
        return new NotificationEvent.NotificationReadEvent(NOTIFICATION_ID, USER, readAt,
                notification().readAt(readAt).version(1).build());
    }
}
