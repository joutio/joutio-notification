package com.joutio.notification.application.handler.event;

import com.joutio.identity.domain.event.UserEvent;
import com.joutio.matchmaking.domain.event.ChallengeEvent;
import com.joutio.matchmaking.domain.event.RoomEvent;
import com.joutio.matchmaking.domain.identifier.ChallengeIdentifier;
import com.joutio.matchmaking.domain.identifier.RoomIdentifier;
import com.joutio.notification.application.port.out.ActorPseudonymPort;
import com.joutio.notification.application.port.out.NotificationEventStorePort;
import com.joutio.notification.application.port.out.NotificationPreferencesRepositoryPort;
import com.joutio.notification.application.port.out.NotificationRepositoryPort;
import com.joutio.notification.domain.command.NotificationCommand;
import com.joutio.notification.domain.identifier.GameIdentifier;
import com.joutio.notification.domain.identifier.NotificationIdentifier;
import com.joutio.notification.domain.identifier.NotificationSourceIdentifier;
import com.joutio.notification.domain.identifier.PlayerIdentifier;
import com.joutio.notification.domain.identifier.TopicIdentifier;
import com.joutio.notification.domain.model.ActorPseudonym;
import com.joutio.notification.domain.model.ActorSnapshot;
import com.joutio.notification.domain.model.NotificationCategory;
import com.joutio.notification.domain.model.NotificationType;
import com.joutio.notification.domain.model.TopicUnpublishReason;
import com.joutio.notification.domain.query.Notification;
import com.joutio.player.domain.event.PlayerFollowEvent;
import com.joutio.theme.domain.event.QuestionReportEvent;
import com.joutio.theme.domain.event.TopicEvent;
import org.axonframework.commandhandling.gateway.CommandGateway;
import org.axonframework.config.ProcessingGroup;
import org.axonframework.eventhandling.EventHandler;
import org.jspecify.annotations.Nullable;
import org.springframework.stereotype.Component;

import java.time.Instant;

/**
 * Les faits des autres contextes deviennent des notifications. L'identifiant est tiré du type, de la source et du
 * destinataire : une relecture ne crée rien deux fois (garde du read model, puis de l'event store pour une
 * notification déjà supprimée). Une catégorie coupée ne crée rien, sauf pour une notification obligatoire.
 * <p>
 * Défis ({@code sourceId = challengeId}) : l'invitation et la réponse. Salles ({@code sourceId = roomId}) : seul
 * l'appel d'un joueur absent (« wizz »). Expirer et supprimer passent par une commande par notification trouvée.
 */
@Component
@ProcessingGroup("notification-ingestion")
public class NotificationIngestionHandler {

    private final CommandGateway commands;
    private final NotificationRepositoryPort notifications;
    private final NotificationPreferencesRepositoryPort preferences;
    private final NotificationEventStorePort eventStore;
    private final ActorPseudonymPort pseudonyms;

    public NotificationIngestionHandler(CommandGateway commands,
                                        NotificationRepositoryPort notifications,
                                        NotificationPreferencesRepositoryPort preferences,
                                        NotificationEventStorePort eventStore,
                                        ActorPseudonymPort pseudonyms) {
        this.commands = commands;
        this.notifications = notifications;
        this.preferences = preferences;
        this.eventStore = eventStore;
        this.pseudonyms = pseudonyms;
    }

    // ============================== Joueurs ==============================

    @EventHandler
    public void on(PlayerFollowEvent.PlayerFollowedEvent event) {
        PlayerIdentifier follower = player(event.followerId().value());
        NotificationSourceIdentifier source = new NotificationSourceIdentifier(follower.value());
        PlayerIdentifier followed = player(event.followedId().value());
        create(NotificationIdentifier.of(NotificationType.FOLLOW, source, followed),
                followed,
                NotificationType.FOLLOW,
                follower,
                source,
                null,
                null,
                null,
                null);
    }

    // ============================== Compte ==============================

    /**
     * Suspension : information obligatoire, gardée pour être lue après la réactivation.
     */
    @EventHandler
    public void on(UserEvent.UserSuspendedEvent event) {
        PlayerIdentifier recipient = player(event.userId().value());
        NotificationSourceIdentifier source = new NotificationSourceIdentifier(event.suspensionId().value());
        create(NotificationIdentifier.of(NotificationType.ACCOUNT_SUSPENDED, source, recipient),
                recipient,
                NotificationType.ACCOUNT_SUSPENDED,
                null,
                source,
                null,
                null,
                null,
                null);
    }

    // ============================== Sujets ==============================

    /**
     * Signalement d'une question : le créateur du sujet est prévenu, sans jamais connaître le signalant.
     */
    @EventHandler
    public void on(QuestionReportEvent.QuestionReportedEvent event) {
        PlayerIdentifier creator = player(event.topicCreatorId().value());
        NotificationSourceIdentifier source = new NotificationSourceIdentifier(event.reportId().value());
        create(NotificationIdentifier.of(NotificationType.QUESTION_REPORTED, source, creator),
                creator,
                NotificationType.QUESTION_REPORTED,
                null,
                source,
                new TopicIdentifier(event.topicId().value()),
                null,
                null,
                null);
    }

    /**
     * Sujet repassé en brouillon sans que son créateur l'ait décidé (trop peu de questions, compte d'un membre
     * supprimé) : une notification par dépublication.
     */
    @EventHandler
    public void on(TopicEvent.TopicUnpublishedEvent event) {
        TopicUnpublishReason reason = switch (event.reason()) {
            case AUTHOR_REQUEST -> null;
            case NOT_ENOUGH_QUESTIONS -> TopicUnpublishReason.NOT_ENOUGH_QUESTIONS;
            case ACCOUNT_DELETION -> TopicUnpublishReason.ACCOUNT_DELETION;
        };
        if (reason == null || event.unpublishedBy().equals(event.creatorId())) {
            return;
        }
        PlayerIdentifier creator = player(event.creatorId().value());
        TopicIdentifier topic = new TopicIdentifier(event.topicId().value());
        NotificationSourceIdentifier source = new NotificationSourceIdentifier(topic.value());
        create(NotificationIdentifier.of(NotificationType.TOPIC_UNPUBLISHED, source, creator, event.unpublishedAt()),
                creator,
                NotificationType.TOPIC_UNPUBLISHED,
                null,
                source,
                topic,
                null,
                reason,
                null);
    }

    // ======================== Défis (sourceId = challengeId) ========================

    /**
     * Défi ou revanche envoyé : l'adversaire reçoit l'invitation ({@code gameId} : partie d'origine d'une revanche).
     */
    @EventHandler
    public void on(ChallengeEvent.ChallengeIssuedEvent event) {
        PlayerIdentifier opponent = player(event.opponentId().value());
        NotificationSourceIdentifier source = challenge(event.challengeId());
        create(NotificationIdentifier.of(NotificationType.CHALLENGE_RECEIVED, source, opponent),
                opponent,
                NotificationType.CHALLENGE_RECEIVED,
                player(event.challengerId().value()),
                source,
                new TopicIdentifier(event.topicId().value()),
                game(event.sourceGameId()),
                null,
                event.expiresAt());
    }

    /**
     * Relance : l'invitation précédente est supprimée et une nouvelle est créée non lue (nouveau push).
     */
    @EventHandler
    public void on(ChallengeEvent.ChallengeRemindedEvent event) {
        NotificationSourceIdentifier source = challenge(event.challengeId());
        PlayerIdentifier opponent = player(event.opponentId().value());
        delete(source, NotificationType.CHALLENGE_RECEIVED);
        create(NotificationIdentifier.of(NotificationType.CHALLENGE_RECEIVED, source, opponent, event.remindedAt()),
                opponent,
                NotificationType.CHALLENGE_RECEIVED,
                player(event.challengerId().value()),
                source,
                new TopicIdentifier(event.topicId().value()),
                game(event.sourceGameId()),
                null,
                event.expiresAt());
    }

    /** Défi accepté : l'invitation n'est plus actionnable. */
    @EventHandler
    public void on(ChallengeEvent.ChallengeAcceptedEvent event) {
        expire(challenge(event.challengeId()), NotificationType.CHALLENGE_RECEIVED);
    }

    /** Le salon du défi accepté est ouvert : le lanceur est prévenu qu'il l'attend. */
    @EventHandler
    public void on(ChallengeEvent.ChallengeRoomOpenedEvent event) {
        NotificationSourceIdentifier source = challenge(event.challengeId());
        PlayerIdentifier challenger = player(event.challengerId().value());
        create(NotificationIdentifier.of(NotificationType.CHALLENGE_ACCEPTED, source, challenger),
                challenger,
                NotificationType.CHALLENGE_ACCEPTED,
                player(event.opponentId().value()),
                source,
                new TopicIdentifier(event.topicId().value()),
                null,
                null,
                null);
    }

    @EventHandler
    public void on(ChallengeEvent.ChallengeDeclinedEvent event) {
        NotificationSourceIdentifier source = challenge(event.challengeId());
        PlayerIdentifier challenger = player(event.challengerId().value());
        expire(source, NotificationType.CHALLENGE_RECEIVED);
        create(NotificationIdentifier.of(NotificationType.CHALLENGE_DECLINED, source, challenger),
                challenger,
                NotificationType.CHALLENGE_DECLINED,
                player(event.opponentId().value()),
                source,
                null,
                null,
                null,
                null);
    }

    /**
     * Défi annulé : l'invitation est supprimée (le client ferme sa modale).
     */
    @EventHandler
    public void on(ChallengeEvent.ChallengeCancelledEvent event) {
        delete(challenge(event.challengeId()), NotificationType.CHALLENGE_RECEIVED);
    }

    @EventHandler
    public void on(ChallengeEvent.ChallengeExpiredEvent event) {
        expire(challenge(event.challengeId()), NotificationType.CHALLENGE_RECEIVED);
    }

    /**
     * Filet : la purge suit normalement un état terminal déjà traité.
     */
    @EventHandler
    public void on(ChallengeEvent.ChallengePurgedEvent event) {
        expire(challenge(event.challengeId()), NotificationType.CHALLENGE_RECEIVED);
    }

    // ======================== Salles (sourceId = roomId) ========================

    /**
     * Wizz : l'appel précédent est supprimé et un nouveau est créé non lu (nouveau push).
     */
    @EventHandler
    public void on(RoomEvent.RoomRemindedEvent event) {
        NotificationSourceIdentifier source = room(event.roomId());
        PlayerIdentifier target = player(event.targetId().value());
        delete(source, NotificationType.WIZZ);
        create(NotificationIdentifier.of(NotificationType.WIZZ, source, target, event.remindedAt()),
                target,
                NotificationType.WIZZ,
                player(event.playerId().value()),
                source,
                null,
                null,
                null,
                null);
    }

    /**
     * Le joueur appelé est arrivé : sa relance est honorée.
     */
    @EventHandler
    public void on(RoomEvent.RoomEnteredEvent event) {
        PlayerIdentifier entered = player(event.playerId().value());
        for (Notification wizz : notifications.findBySource(room(event.roomId()), NotificationType.WIZZ)) {
            if (wizz.recipientId().equals(entered)) {
                commands.send(new NotificationCommand.ExpireNotificationCommand(wizz.notificationId()));
            }
        }
    }

    @EventHandler
    public void on(RoomEvent.RoomCompletedEvent event) {
        expire(room(event.roomId()), NotificationType.WIZZ);
    }

    @EventHandler
    public void on(RoomEvent.RoomCancelledEvent event) {
        expire(room(event.roomId()), NotificationType.WIZZ);
    }

    @EventHandler
    public void on(RoomEvent.RoomExpiredEvent event) {
        expire(room(event.roomId()), NotificationType.WIZZ);
    }

    @EventHandler
    public void on(RoomEvent.RoomFailedEvent event) {
        expire(room(event.roomId()), NotificationType.WIZZ);
    }

    /**
     * Filet : la purge suit normalement un état terminal déjà traité.
     */
    @EventHandler
    public void on(RoomEvent.RoomPurgedEvent event) {
        expire(room(event.roomId()), NotificationType.WIZZ);
    }

    // =====================================================================

    private void expire(NotificationSourceIdentifier source, NotificationType type) {
        for (Notification notification : notifications.findBySource(source, type)) {
            commands.send(new NotificationCommand.ExpireNotificationCommand(notification.notificationId()));
        }
    }

    private void delete(NotificationSourceIdentifier source, NotificationType type) {
        for (Notification notification : notifications.findBySource(source, type)) {
            commands.send(new NotificationCommand.DeleteNotificationCommand(
                    notification.notificationId(),
                    notification.recipientId()));
        }
    }

    private void create(NotificationIdentifier notificationId,
                        PlayerIdentifier recipientId,
                        NotificationType type,
                        @Nullable PlayerIdentifier actorId,
                        NotificationSourceIdentifier sourceId,
                        @Nullable TopicIdentifier topicId,
                        @Nullable GameIdentifier gameId,
                        @Nullable TopicUnpublishReason topicUnpublishReason,
                        @Nullable Instant expiresAt) {
        if (!type.mandatory() && !enabled(recipientId, type.category(gameId))) {
            return;
        }
        // Après une suppression, la ligne n'existe plus : l'event store reste la garde durable.
        if (notifications.exists(notificationId) || eventStore.exists(notificationId)) {
            return;
        }
        commands.send(
                new NotificationCommand.CreateNotificationCommand(
                        notificationId,
                        recipientId,
                        type,
                        actor(actorId),
                        sourceId,
                        topicId,
                        gameId,
                        topicUnpublishReason,
                        expiresAt
                )
        );
    }

    private @Nullable ActorSnapshot actor(@Nullable PlayerIdentifier actorId) {
        if (actorId == null) {
            return null;
        }
        ActorPseudonym pseudonym = pseudonyms.find(actorId).orElse(null);
        return new ActorSnapshot(actorId, pseudonym);
    }

    private boolean enabled(PlayerIdentifier playerId, NotificationCategory category) {
        return preferences.find(playerId)
                .map(found -> found.enabled(category))
                .orElse(true);
    }

    private static PlayerIdentifier player(String value) {
        return new PlayerIdentifier(value);
    }

    private static NotificationSourceIdentifier challenge(ChallengeIdentifier challengeId) {
        return new NotificationSourceIdentifier(challengeId.value());
    }

    private static NotificationSourceIdentifier room(RoomIdentifier roomId) {
        return new NotificationSourceIdentifier(roomId.value());
    }

    private static @Nullable GameIdentifier game(com.joutio.matchmaking.domain.identifier.@Nullable GameIdentifier gameId) {
        if (gameId == null) {
            return null;
        }
        return new GameIdentifier(gameId.value());
    }
}
