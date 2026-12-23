package com.joutio.notification.application.aggregate;

import com.joutio.notification.domain.command.NotificationCommand;
import com.joutio.notification.domain.event.NotificationEvent;
import com.joutio.notification.domain.exception.NotificationProblems;
import com.joutio.notification.domain.identifier.GameIdentifier;
import com.joutio.notification.domain.identifier.NotificationIdentifier;
import com.joutio.notification.domain.identifier.NotificationSourceIdentifier;
import com.joutio.notification.domain.identifier.PlayerIdentifier;
import com.joutio.notification.domain.model.ActorPseudonym;
import com.joutio.notification.domain.model.ActorSnapshot;
import com.joutio.notification.domain.model.NotificationType;
import org.axonframework.test.aggregate.AggregateTestFixture;
import org.junit.jupiter.api.Test;

import java.time.Instant;

class NotificationAggregateTest {

    private static final PlayerIdentifier RECIPIENT = new PlayerIdentifier("recipient");
    private static final PlayerIdentifier STRANGER = new PlayerIdentifier("stranger");
    private static final ActorSnapshot ACTOR =
            new ActorSnapshot(new PlayerIdentifier("actor"), new ActorPseudonym("Alice"));
    private static final NotificationSourceIdentifier ROOM = new NotificationSourceIdentifier("room-1");
    private static final NotificationIdentifier ID =
            NotificationIdentifier.of(NotificationType.CHALLENGE_RECEIVED, ROOM, RECIPIENT);
    private static final GameIdentifier GAME = new GameIdentifier("game-1");
    private static final Instant CREATED_AT = Instant.parse("2026-12-03T10:00:00Z");
    private static final Instant EXPIRES_AT = Instant.parse("2026-12-03T10:45:00Z");
    private static final Instant LATER = Instant.parse("2026-12-03T10:10:00Z");

    private final AggregateTestFixture<NotificationAggregate> fixture =
            new AggregateTestFixture<>(NotificationAggregate.class);

    private static NotificationEvent.NotificationCreatedEvent created() {
        return new NotificationEvent.NotificationCreatedEvent(
                ID,
                RECIPIENT,
                NotificationType.CHALLENGE_RECEIVED,
                ACTOR,
                ROOM,
                null,
                null,
                null,
                EXPIRES_AT,
                CREATED_AT);
    }

    @Test
    void create_emitsTheFact() {
        fixture.givenCurrentTime(CREATED_AT)
                .when(new NotificationCommand.CreateNotificationCommand(
                        ID,
                        RECIPIENT,
                        NotificationType.CHALLENGE_RECEIVED,
                        ACTOR,
                        ROOM,
                        null,
                        null,
                        null,
                        EXPIRES_AT))
                .expectEvents(created());
    }

    @Test
    void create_anonymousTypeWithActor_isRefused() {
        NotificationIdentifier reportId = NotificationIdentifier.of(
                NotificationType.QUESTION_REPORTED,
                new NotificationSourceIdentifier("report-1"),
                RECIPIENT);
        fixture.givenCurrentTime(CREATED_AT)
                .when(new NotificationCommand.CreateNotificationCommand(
                        reportId,
                        RECIPIENT,
                        NotificationType.QUESTION_REPORTED,
                        ACTOR,
                        new NotificationSourceIdentifier("report-1"),
                        null,
                        null,
                        null,
                        null))
                .expectException(NotificationProblems.AnonymousNotificationActorProblem.class);
    }

    @Test
    void markRead_byRecipient_once() {
        fixture.givenCurrentTime(LATER).andGiven(created())
                .when(new NotificationCommand.MarkNotificationReadCommand(ID, RECIPIENT))
                .expectEvents(new NotificationEvent.NotificationReadEvent(ID, RECIPIENT, LATER));
    }

    @Test
    void markRead_alreadyRead_emitsNothing() {
        fixture.givenCurrentTime(LATER).andGiven(created(), new NotificationEvent.NotificationReadEvent(ID, RECIPIENT, LATER))
                .when(new NotificationCommand.MarkNotificationReadCommand(ID, RECIPIENT))
                .expectNoEvents();
    }

    @Test
    void markRead_byAnotherPlayer_isRefused() {
        fixture.givenCurrentTime(LATER).andGiven(created())
                .when(new NotificationCommand.MarkNotificationReadCommand(ID, STRANGER))
                .expectException(NotificationProblems.NotNotificationRecipientProblem.class);
    }

    @Test
    void expire_beforeItsDeadline() {
        fixture.givenCurrentTime(LATER).andGiven(created())
                .when(new NotificationCommand.ExpireNotificationCommand(ID))
                .expectEvents(new NotificationEvent.NotificationExpiredEvent(ID, RECIPIENT, LATER));
    }

    @Test
    void expire_alreadyExpired_emitsNothing() {
        fixture.givenCurrentTime(EXPIRES_AT)
                .andGiven(created(), new NotificationEvent.NotificationExpiredEvent(ID, RECIPIENT, LATER))
                .when(new NotificationCommand.ExpireNotificationCommand(ID))
                .expectNoEvents();
    }

    @Test
    void delete_byRecipient_marksDeleted() {
        fixture.givenCurrentTime(LATER).andGiven(created())
                .when(new NotificationCommand.DeleteNotificationCommand(ID, RECIPIENT))
                .expectEvents(new NotificationEvent.NotificationDeletedEvent(ID, RECIPIENT, LATER))
                .expectMarkedDeleted();
    }

    @Test
    void delete_byAnotherPlayer_isRefused() {
        fixture.givenCurrentTime(LATER).andGiven(created())
                .when(new NotificationCommand.DeleteNotificationCommand(ID, STRANGER))
                .expectException(NotificationProblems.NotNotificationRecipientProblem.class);
    }
}
