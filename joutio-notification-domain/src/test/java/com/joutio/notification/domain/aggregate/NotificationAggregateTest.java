package com.joutio.notification.domain.aggregate;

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
        fixture.givenNoPriorActivity()
                .when(new NotificationCommand.CreateNotificationCommand(
                        ID,
                        RECIPIENT,
                        NotificationType.CHALLENGE_RECEIVED,
                        ACTOR,
                        ROOM,
                        null,
                        null,
                        null,
                        EXPIRES_AT,
                        CREATED_AT))
                .expectEvents(created());
    }

    @Test
    void create_anonymousTypeWithActor_isRefused() {
        NotificationIdentifier reportId = NotificationIdentifier.of(
                NotificationType.QUESTION_REPORTED,
                new NotificationSourceIdentifier("report-1"),
                RECIPIENT);
        fixture.givenNoPriorActivity()
                .when(new NotificationCommand.CreateNotificationCommand(
                        reportId,
                        RECIPIENT,
                        NotificationType.QUESTION_REPORTED,
                        ACTOR,
                        new NotificationSourceIdentifier("report-1"),
                        null,
                        null,
                        null,
                        null,
                        CREATED_AT))
                .expectException(NotificationProblems.AnonymousNotificationActorProblem.class);
    }

    @Test
    void markRead_byRecipient_once() {
        fixture.given(created())
                .when(new NotificationCommand.MarkNotificationReadCommand(ID, RECIPIENT, LATER))
                .expectEvents(new NotificationEvent.NotificationReadEvent(ID, RECIPIENT, LATER));
    }

    @Test
    void markRead_alreadyRead_emitsNothing() {
        fixture.given(created(), new NotificationEvent.NotificationReadEvent(ID, RECIPIENT, LATER))
                .when(new NotificationCommand.MarkNotificationReadCommand(ID, RECIPIENT, LATER))
                .expectNoEvents();
    }

    @Test
    void markRead_byAnotherPlayer_isRefused() {
        fixture.given(created())
                .when(new NotificationCommand.MarkNotificationReadCommand(ID, STRANGER, LATER))
                .expectException(NotificationProblems.NotNotificationRecipientProblem.class);
    }

    @Test
    void markUnread_afterRead() {
        fixture.given(created(), new NotificationEvent.NotificationReadEvent(ID, RECIPIENT, LATER))
                .when(new NotificationCommand.MarkNotificationUnreadCommand(ID, RECIPIENT, LATER))
                .expectEvents(new NotificationEvent.NotificationUnreadEvent(ID, RECIPIENT, LATER));
    }

    @Test
    void markUnread_whenUnread_emitsNothing() {
        fixture.given(created())
                .when(new NotificationCommand.MarkNotificationUnreadCommand(ID, RECIPIENT, LATER))
                .expectNoEvents();
    }

    @Test
    void expire_beforeItsDeadline() {
        fixture.given(created())
                .when(new NotificationCommand.ExpireNotificationCommand(ID, LATER))
                .expectEvents(new NotificationEvent.NotificationExpiredEvent(ID, RECIPIENT, LATER));
    }

    @Test
    void expire_alreadyExpiredAtThatDate_emitsNothing() {
        fixture.given(created(), new NotificationEvent.NotificationExpiredEvent(ID, RECIPIENT, LATER))
                .when(new NotificationCommand.ExpireNotificationCommand(ID, EXPIRES_AT))
                .expectNoEvents();
    }

    @Test
    void attachGame_once() {
        fixture.given(created())
                .when(new NotificationCommand.AttachNotificationGameCommand(ID, GAME))
                .expectEvents(new NotificationEvent.NotificationGameAttachedEvent(ID, RECIPIENT, GAME));
    }

    @Test
    void attachGame_sameGame_emitsNothing() {
        fixture.given(created(), new NotificationEvent.NotificationGameAttachedEvent(ID, RECIPIENT, GAME))
                .when(new NotificationCommand.AttachNotificationGameCommand(ID, GAME))
                .expectNoEvents();
    }

    @Test
    void delete_byRecipient_marksDeleted() {
        fixture.given(created())
                .when(new NotificationCommand.DeleteNotificationCommand(ID, RECIPIENT, LATER))
                .expectEvents(new NotificationEvent.NotificationDeletedEvent(ID, RECIPIENT, LATER))
                .expectMarkedDeleted();
    }

    @Test
    void delete_byAnotherPlayer_isRefused() {
        fixture.given(created())
                .when(new NotificationCommand.DeleteNotificationCommand(ID, STRANGER, LATER))
                .expectException(NotificationProblems.NotNotificationRecipientProblem.class);
    }
}
