package com.joutio.notification.application.handler.event;

import com.joutio.identity.domain.event.UserEvent;
import com.joutio.identity.domain.identifier.UserIdentifier;
import com.joutio.identity.domain.identifier.UserSuspensionIdentifier;
import com.joutio.identity.domain.model.EmailAddress;
import com.joutio.identity.domain.model.UserSuspensionReason;
import com.joutio.matchmaking.domain.event.ChallengeEvent;
import com.joutio.matchmaking.domain.event.RoomEvent;
import com.joutio.matchmaking.domain.identifier.ChallengeIdentifier;
import com.joutio.matchmaking.domain.identifier.RoomIdentifier;
import com.joutio.matchmaking.domain.model.ChallengeCancelReason;
import com.joutio.matchmaking.domain.model.RoomOrigin;
import com.joutio.notification.application.port.out.ActorPseudonymPort;
import com.joutio.notification.application.port.out.NotificationEventStorePort;
import com.joutio.notification.application.port.out.NotificationPreferencesRepositoryPort;
import com.joutio.notification.application.port.out.NotificationRepositoryPort;
import com.joutio.notification.domain.command.NotificationCommand;
import com.joutio.notification.domain.identifier.GameIdentifier;
import com.joutio.notification.domain.identifier.NotificationIdentifier;
import com.joutio.notification.domain.identifier.NotificationSourceIdentifier;
import com.joutio.notification.domain.identifier.PlayerIdentifier;
import com.joutio.notification.domain.model.ActorPseudonym;
import com.joutio.notification.domain.model.ActorSnapshot;
import com.joutio.notification.domain.model.DisabledCategories;
import com.joutio.notification.domain.model.NotificationCategory;
import com.joutio.notification.domain.model.NotificationType;
import com.joutio.notification.domain.model.TopicUnpublishReason;
import com.joutio.notification.domain.query.Notification;
import com.joutio.notification.domain.query.NotificationPreferences;
import com.joutio.player.domain.event.PlayerFollowEvent;
import com.joutio.theme.domain.event.QuestionReportEvent;
import com.joutio.theme.domain.event.TopicEvent;
import com.joutio.theme.domain.identifier.QuestionIdentifier;
import com.joutio.theme.domain.identifier.QuestionReportIdentifier;
import com.joutio.theme.domain.identifier.QuestionReportThreadIdentifier;
import com.joutio.theme.domain.model.PlayableQuestions;
import org.axonframework.commandhandling.gateway.CommandGateway;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.mockito.ArgumentCaptor;

import java.time.Instant;
import java.util.List;
import java.util.Optional;
import java.util.Set;

import static org.assertj.core.api.Assertions.assertThat;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.never;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.verifyNoInteractions;
import static org.mockito.Mockito.when;

class NotificationIngestionHandlerTest {

    private static final Instant AT = Instant.parse("2026-12-03T10:00:00Z");
    private static final PlayerIdentifier ALICE = new PlayerIdentifier("alice");
    private static final PlayerIdentifier BOB = new PlayerIdentifier("bob");
    private static final NotificationSourceIdentifier ROOM = new NotificationSourceIdentifier("room-1");
    private static final NotificationSourceIdentifier CHALLENGE = new NotificationSourceIdentifier("challenge-1");
    private static final ChallengeIdentifier CHALLENGE_ID = new ChallengeIdentifier("challenge-1");
    private static final com.joutio.matchmaking.domain.identifier.PlayerIdentifier CHALLENGER =
            new com.joutio.matchmaking.domain.identifier.PlayerIdentifier("alice");
    private static final com.joutio.matchmaking.domain.identifier.PlayerIdentifier OPPONENT =
            new com.joutio.matchmaking.domain.identifier.PlayerIdentifier("bob");
    private static final com.joutio.matchmaking.domain.identifier.TopicIdentifier TOPIC =
            new com.joutio.matchmaking.domain.identifier.TopicIdentifier("topic-1");

    private final CommandGateway commands = mock(CommandGateway.class);
    private final NotificationRepositoryPort notifications = mock(NotificationRepositoryPort.class);
    private final NotificationPreferencesRepositoryPort preferences = mock(NotificationPreferencesRepositoryPort.class);
    private final NotificationEventStorePort eventStore = mock(NotificationEventStorePort.class);
    private final ActorPseudonymPort pseudonyms = mock(ActorPseudonymPort.class);
    private final NotificationIngestionHandler handler =
            new NotificationIngestionHandler(commands, notifications, preferences, eventStore, pseudonyms);

    @BeforeEach
    void setUp() {
        when(preferences.find(any())).thenReturn(Optional.empty());
        when(pseudonyms.find(any())).thenReturn(Optional.empty());
        when(notifications.findBySource(any(), any())).thenReturn(List.of());
    }

    private NotificationCommand.CreateNotificationCommand created() {
        ArgumentCaptor<NotificationCommand.CreateNotificationCommand> captor =
                ArgumentCaptor.forClass(NotificationCommand.CreateNotificationCommand.class);
        verify(commands).send(captor.capture());
        return captor.getValue();
    }

    private static Notification notification(NotificationType type, PlayerIdentifier recipient) {
        return notification(type, ROOM, recipient);
    }

    private static Notification notification(NotificationType type, NotificationSourceIdentifier source,
                                             PlayerIdentifier recipient) {
        return new Notification(
                NotificationIdentifier.of(type, source, recipient),
                recipient,
                type,
                null,
                source,
                null,
                null,
                null,
                null,
                null,
                AT,
                0);
    }

    private static ChallengeEvent.ChallengeIssuedEvent challenge(
            com.joutio.matchmaking.domain.identifier.GameIdentifier sourceGame) {
        return new ChallengeEvent.ChallengeIssuedEvent(CHALLENGE_ID, CHALLENGER, OPPONENT, TOPIC, sourceGame,
                AT.plusSeconds(600), AT);
    }

    @Test
    void follow_namesTheFollowerWithItsPseudonym() {
        when(pseudonyms.find(ALICE)).thenReturn(Optional.of(new ActorPseudonym("Alice")));

        handler.on(new PlayerFollowEvent.PlayerFollowedEvent(
                new com.joutio.player.domain.identifier.PlayerIdentifier("alice"),
                new com.joutio.player.domain.identifier.PlayerIdentifier("bob"),
                AT));

        NotificationCommand.CreateNotificationCommand command = created();
        assertThat(command.recipientId()).isEqualTo(BOB);
        assertThat(command.type()).isEqualTo(NotificationType.FOLLOW);
        assertThat(command.actor()).isEqualTo(new ActorSnapshot(ALICE, new ActorPseudonym("Alice")));
    }

    @Test
    void challenge_isSkippedWhenRoomsAreDisabled() {
        DisabledCategories rooms = DisabledCategories.none().with(NotificationCategory.ROOM);
        when(preferences.find(BOB)).thenReturn(Optional.of(new NotificationPreferences(BOB, rooms, 0)));

        handler.on(challenge(null));

        verifyNoInteractions(commands);
    }

    @Test
    void rematch_followsItsOwnCategory() {
        DisabledCategories rooms = DisabledCategories.none().with(NotificationCategory.ROOM);
        when(preferences.find(BOB)).thenReturn(Optional.of(new NotificationPreferences(BOB, rooms, 0)));

        handler.on(challenge(new com.joutio.matchmaking.domain.identifier.GameIdentifier("game-0")));

        NotificationCommand.CreateNotificationCommand command = created();
        assertThat(command.type()).isEqualTo(NotificationType.CHALLENGE_RECEIVED);
        assertThat(command.gameId()).isEqualTo(new GameIdentifier("game-0"));
        assertThat(command.expiresAt()).isEqualTo(AT.plusSeconds(600));
    }

    @Test
    void replay_afterDeletion_createsNothing() {
        when(eventStore.exists(any())).thenReturn(true);

        handler.on(challenge(null));

        verify(commands, never()).send(any());
    }

    @Test
    void suspension_isMandatory() {
        DisabledCategories everything = DisabledCategories.none()
                .with(NotificationCategory.FOLLOW)
                .with(NotificationCategory.ROOM);
        when(preferences.find(BOB)).thenReturn(Optional.of(new NotificationPreferences(BOB, everything, 0)));

        handler.on(new UserEvent.UserSuspendedEvent(
                new UserIdentifier("bob"),
                new EmailAddress("bob@joutio.dev"),
                new UserSuspensionIdentifier("suspension-1"),
                UserSuspensionReason.HARASSMENT,
                null,
                new UserIdentifier("admin"),
                AT,
                null));

        NotificationCommand.CreateNotificationCommand command = created();
        assertThat(command.type()).isEqualTo(NotificationType.ACCOUNT_SUSPENDED);
        assertThat(command.sourceId()).isEqualTo(new NotificationSourceIdentifier("suspension-1"));
    }

    @Test
    void report_staysAnonymous() {
        handler.on(new QuestionReportEvent.QuestionReportedEvent(
                new QuestionReportThreadIdentifier("thread-1"),
                new QuestionReportIdentifier("report-1"),
                new QuestionIdentifier("question-1"),
                new com.joutio.theme.domain.identifier.TopicIdentifier("topic-1"),
                new com.joutio.theme.domain.identifier.PlayerIdentifier("bob"),
                new com.joutio.theme.domain.identifier.PlayerIdentifier("alice"),
                null,
                null,
                null,
                null,
                null,
                AT));

        NotificationCommand.CreateNotificationCommand command = created();
        assertThat(command.recipientId()).isEqualTo(BOB);
        assertThat(command.actor()).isNull();
    }

    private static TopicEvent.TopicUnpublishedEvent unpublished(com.joutio.theme.domain.model.TopicUnpublishReason reason,
                                                                String by) {
        return new TopicEvent.TopicUnpublishedEvent(
                new com.joutio.theme.domain.identifier.TopicIdentifier("topic-1"),
                new com.joutio.theme.domain.identifier.PlayerIdentifier("bob"),
                reason,
                new PlayableQuestions(6),
                new com.joutio.theme.domain.identifier.PlayerIdentifier(by),
                AT);
    }

    @Test
    void unpublishedTopic_byAnotherPlayer_warnsTheCreatorWithTheReason() {
        handler.on(unpublished(com.joutio.theme.domain.model.TopicUnpublishReason.NOT_ENOUGH_QUESTIONS, "alice"));

        NotificationCommand.CreateNotificationCommand command = created();
        assertThat(command.type()).isEqualTo(NotificationType.TOPIC_UNPUBLISHED);
        assertThat(command.topicUnpublishReason()).isEqualTo(TopicUnpublishReason.NOT_ENOUGH_QUESTIONS);
        assertThat(command.notificationId()).isEqualTo(NotificationIdentifier.of(
                NotificationType.TOPIC_UNPUBLISHED,
                new NotificationSourceIdentifier("topic-1"),
                BOB,
                AT));
    }

    @Test
    void unpublishedTopic_decidedByItsCreator_isNotNotified() {
        handler.on(unpublished(com.joutio.theme.domain.model.TopicUnpublishReason.AUTHOR_REQUEST, "bob"));
        handler.on(unpublished(com.joutio.theme.domain.model.TopicUnpublishReason.NOT_ENOUGH_QUESTIONS, "bob"));

        verifyNoInteractions(commands);
    }

    @Test
    void presenceReminder_replacesThePreviousWizz() {
        Notification previous = notification(NotificationType.WIZZ, BOB);
        when(notifications.findBySource(ROOM, NotificationType.WIZZ)).thenReturn(List.of(previous));

        handler.on(new RoomEvent.RoomRemindedEvent(
                new RoomIdentifier("room-1"),
                new com.joutio.matchmaking.domain.identifier.PlayerIdentifier("alice"),
                new com.joutio.matchmaking.domain.identifier.PlayerIdentifier("bob"),
                AT,
                AT.plusSeconds(30)));

        verify(commands).send(new NotificationCommand.DeleteNotificationCommand(previous.notificationId(), BOB));
        ArgumentCaptor<Object> sent = ArgumentCaptor.forClass(Object.class);
        verify(commands, org.mockito.Mockito.times(2)).send(sent.capture());
        NotificationCommand.CreateNotificationCommand command =
                (NotificationCommand.CreateNotificationCommand) sent.getAllValues().get(1);
        assertThat(command.type()).isEqualTo(NotificationType.WIZZ);
        assertThat(command.notificationId()).isEqualTo(NotificationIdentifier.of(NotificationType.WIZZ, ROOM, BOB, AT));
        assertThat(command.topicId()).isNull();
    }

    @Test
    void entered_expiresOnlyTheWizzOfThatPlayer() {
        Notification bobs = notification(NotificationType.WIZZ, BOB);
        Notification alices = notification(NotificationType.WIZZ, ALICE);
        when(notifications.findBySource(ROOM, NotificationType.WIZZ)).thenReturn(List.of(bobs, alices));

        handler.on(new RoomEvent.RoomEnteredEvent(
                new RoomIdentifier("room-1"),
                new com.joutio.matchmaking.domain.identifier.PlayerIdentifier("bob"),
                null,
                Set.of(),
                AT));

        verify(commands).send(new NotificationCommand.ExpireNotificationCommand(bobs.notificationId()));
        verify(commands, never()).send(new NotificationCommand.ExpireNotificationCommand(alices.notificationId()));
    }

    @Test
    void issuedChallenge_invitesTheOpponent_onTheChallenge() {
        handler.on(challenge(null));

        NotificationCommand.CreateNotificationCommand command = created();
        assertThat(command.recipientId()).isEqualTo(BOB);
        assertThat(command.type()).isEqualTo(NotificationType.CHALLENGE_RECEIVED);
        assertThat(command.sourceId()).isEqualTo(CHALLENGE);
        assertThat(command.actor()).isEqualTo(new ActorSnapshot(ALICE, null));
    }

    @Test
    void challengeReminder_replacesThePreviousInvitation() {
        Notification previous = notification(NotificationType.CHALLENGE_RECEIVED, CHALLENGE, BOB);
        when(notifications.findBySource(CHALLENGE, NotificationType.CHALLENGE_RECEIVED)).thenReturn(List.of(previous));
        Instant remindedAt = AT.plusSeconds(600);

        handler.on(new ChallengeEvent.ChallengeRemindedEvent(CHALLENGE_ID, CHALLENGER, OPPONENT, TOPIC, null,
                AT.plusSeconds(3600), remindedAt, remindedAt.plusSeconds(600)));

        verify(commands).send(new NotificationCommand.DeleteNotificationCommand(previous.notificationId(), BOB));
        ArgumentCaptor<Object> sent = ArgumentCaptor.forClass(Object.class);
        verify(commands, org.mockito.Mockito.times(2)).send(sent.capture());
        NotificationCommand.CreateNotificationCommand command =
                (NotificationCommand.CreateNotificationCommand) sent.getAllValues().get(1);
        assertThat(command.notificationId()).isEqualTo(
                NotificationIdentifier.of(NotificationType.CHALLENGE_RECEIVED, CHALLENGE, BOB, remindedAt));
        assertThat(command.expiresAt()).isEqualTo(AT.plusSeconds(3600));
    }

    @Test
    void acceptedChallenge_expiresTheInvitation() {
        Notification invitation = notification(NotificationType.CHALLENGE_RECEIVED, CHALLENGE, BOB);
        when(notifications.findBySource(CHALLENGE, NotificationType.CHALLENGE_RECEIVED))
                .thenReturn(List.of(invitation));

        handler.on(new ChallengeEvent.ChallengeAcceptedEvent(CHALLENGE_ID, CHALLENGER, OPPONENT, TOPIC, null, AT));

        verify(commands).send(new NotificationCommand.ExpireNotificationCommand(invitation.notificationId()));
        org.mockito.Mockito.verifyNoMoreInteractions(commands);
    }

    @Test
    void openedChallengeRoom_tellsTheChallenger() {
        handler.on(new ChallengeEvent.ChallengeRoomOpenedEvent(CHALLENGE_ID, CHALLENGER, OPPONENT, TOPIC,
                new RoomIdentifier("room-1"), AT));

        ArgumentCaptor<Object> sent = ArgumentCaptor.forClass(Object.class);
        verify(commands).send(sent.capture());
        NotificationCommand.CreateNotificationCommand command =
                (NotificationCommand.CreateNotificationCommand) sent.getValue();
        assertThat(command.type()).isEqualTo(NotificationType.CHALLENGE_ACCEPTED);
        assertThat(command.recipientId()).isEqualTo(ALICE);
        assertThat(command.sourceId()).isEqualTo(CHALLENGE);
    }

    @Test
    void declinedChallenge_tellsTheChallenger() {
        handler.on(new ChallengeEvent.ChallengeDeclinedEvent(CHALLENGE_ID, CHALLENGER, OPPONENT, TOPIC, AT));

        NotificationCommand.CreateNotificationCommand command = created();
        assertThat(command.type()).isEqualTo(NotificationType.CHALLENGE_DECLINED);
        assertThat(command.recipientId()).isEqualTo(ALICE);
        assertThat(command.sourceId()).isEqualTo(CHALLENGE);
    }

    @Test
    void cancelledChallenge_deletesTheInvitation() {
        Notification invitation = notification(NotificationType.CHALLENGE_RECEIVED, CHALLENGE, BOB);
        when(notifications.findBySource(CHALLENGE, NotificationType.CHALLENGE_RECEIVED))
                .thenReturn(List.of(invitation));

        handler.on(new ChallengeEvent.ChallengeCancelledEvent(CHALLENGE_ID, CHALLENGER, OPPONENT,
                ChallengeCancelReason.PLAYER_CANCELLED, AT));

        verify(commands).send(new NotificationCommand.DeleteNotificationCommand(invitation.notificationId(), BOB));
    }

    @Test
    void expiredChallenge_expiresTheInvitation() {
        Notification invitation = notification(NotificationType.CHALLENGE_RECEIVED, CHALLENGE, BOB);
        when(notifications.findBySource(CHALLENGE, NotificationType.CHALLENGE_RECEIVED))
                .thenReturn(List.of(invitation));

        handler.on(new ChallengeEvent.ChallengeExpiredEvent(CHALLENGE_ID, CHALLENGER, OPPONENT, AT));

        verify(commands).send(new NotificationCommand.ExpireNotificationCommand(invitation.notificationId()));
    }

    @Test
    void completedRoom_expiresTheWizz() {
        Notification wizz = notification(NotificationType.WIZZ, BOB);
        when(notifications.findBySource(ROOM, NotificationType.WIZZ)).thenReturn(List.of(wizz));

        handler.on(new RoomEvent.RoomCompletedEvent(
                new RoomIdentifier("room-1"),
                new com.joutio.matchmaking.domain.identifier.GameIdentifier("game-1"),
                RoomOrigin.CHALLENGE,
                CHALLENGER,
                Set.of(),
                AT));

        verify(commands).send(new NotificationCommand.ExpireNotificationCommand(wizz.notificationId()));
    }
}
