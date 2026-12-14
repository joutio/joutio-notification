package com.joutio.notification.application.handler.event;

import com.joutio.identity.domain.event.UserEvent;
import com.joutio.matchmaking.domain.event.RoomEvent;
import com.joutio.matchmaking.domain.identifier.RoomIdentifier;
import com.joutio.matchmaking.domain.model.RoomReminderStage;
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
import com.joutio.notification.domain.port.out.ActorPseudonymPort;
import com.joutio.notification.domain.port.out.NotificationEventStorePort;
import com.joutio.notification.domain.port.out.NotificationPreferencesRepositoryPort;
import com.joutio.notification.domain.port.out.NotificationRepositoryPort;
import com.joutio.notification.domain.query.Notification;
import com.joutio.notification.domain.query.NotificationPreferences;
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
 * Salles ({@code sourceId = roomId}) : seuls l'invitation d'un défi et l'appel d'un joueur absent (« wizz ») vont dans
 * la boîte ; expirer, supprimer et rattacher la partie passent par une commande par notification trouvée.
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
                null,
                event.followedAt());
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
                null,
                event.suspendedAt());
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
                null,
                event.reportedAt());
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
                null,
                event.unpublishedAt());
    }

    // ======================== Salles (sourceId = roomId) ========================

    /**
     * Défi ou revanche envoyé : l'invité reçoit l'invitation ({@code gameId} : partie d'origine d'une revanche).
     */
    @EventHandler
    public void on(RoomEvent.RoomCreatedEvent event) {
        if (!event.origin().requiresAcceptance() || event.inviteeId() == null) {
            return;
        }
        PlayerIdentifier invitee = player(event.inviteeId().value());
        NotificationSourceIdentifier source = room(event.roomId());
        create(NotificationIdentifier.of(NotificationType.CHALLENGE_RECEIVED, source, invitee),
                invitee,
                NotificationType.CHALLENGE_RECEIVED,
                player(event.initiatorId().value()),
                source,
                new TopicIdentifier(event.topicId().value()),
                game(event.sourceGameId()),
                null,
                event.expiresAt(),
                event.createdAt());
    }

    /**
     * Relance : l'entrée précédente de la salle est supprimée et une nouvelle est créée non lue (nouveau push).
     * L'invité reçoit une nouvelle invitation, l'absent un {@code WIZZ}.
     */
    @EventHandler
    public void on(RoomEvent.RoomRemindedEvent event) {
        NotificationSourceIdentifier source = room(event.roomId());
        PlayerIdentifier target = player(event.targetId().value());
        PlayerIdentifier caller = player(event.playerId().value());
        NotificationType type = NotificationType.WIZZ;
        TopicIdentifier topic = null;
        GameIdentifier sourceGame = null;
        Instant expiresAt = null;
        if (event.stage() == RoomReminderStage.INVITATION) {
            type = NotificationType.CHALLENGE_RECEIVED;
            topic = new TopicIdentifier(event.topicId().value());
            sourceGame = game(event.sourceGameId());
            expiresAt = event.expiresAt();
        }
        delete(source, type, event.remindedAt());
        create(NotificationIdentifier.of(type, source, target, event.remindedAt()),
                target,
                type,
                caller,
                source,
                topic,
                sourceGame,
                null,
                expiresAt,
                event.remindedAt());
    }

    /**
     * Défi accepté : l'invitation n'est plus actionnable, le lanceur est prévenu.
     */
    @EventHandler
    public void on(RoomEvent.RoomAcceptedEvent event) {
        NotificationSourceIdentifier source = room(event.roomId());
        PlayerIdentifier initiator = player(event.initiatorId().value());
        expire(source, NotificationType.CHALLENGE_RECEIVED, event.acceptedAt());
        create(NotificationIdentifier.of(NotificationType.ROOM_ACCEPTED, source, initiator),
                initiator,
                NotificationType.ROOM_ACCEPTED,
                player(event.inviteeId().value()),
                source,
                new TopicIdentifier(event.topicId().value()),
                null,
                null,
                null,
                event.acceptedAt());
    }

    @EventHandler
    public void on(RoomEvent.RoomDeclinedEvent event) {
        NotificationSourceIdentifier source = room(event.roomId());
        PlayerIdentifier initiator = player(event.initiatorId().value());
        expire(source, NotificationType.CHALLENGE_RECEIVED, event.declinedAt());
        create(NotificationIdentifier.of(NotificationType.CHALLENGE_DECLINED, source, initiator),
                initiator,
                NotificationType.CHALLENGE_DECLINED,
                player(event.inviteeId().value()),
                source,
                null,
                null,
                null,
                null,
                event.declinedAt());
    }

    /**
     * Le joueur appelé est arrivé : sa relance est honorée.
     */
    @EventHandler
    public void on(RoomEvent.RoomEnteredEvent event) {
        PlayerIdentifier entered = player(event.playerId().value());
        for (Notification wizz : notifications.findBySource(room(event.roomId()), NotificationType.WIZZ)) {
            if (wizz.recipientId().equals(entered)) {
                commands.send(new NotificationCommand.ExpireNotificationCommand(
                        wizz.notificationId(),
                        event.enteredAt()));
            }
        }
    }

    /**
     * La partie est créée : les acceptations y mènent, même après la purge de la salle.
     */
    @EventHandler
    public void on(RoomEvent.RoomCompletedEvent event) {
        NotificationSourceIdentifier source = room(event.roomId());
        GameIdentifier game = new GameIdentifier(event.gameId().value());
        for (Notification accepted : notifications.findBySource(source, NotificationType.ROOM_ACCEPTED)) {
            commands.send(new NotificationCommand.AttachNotificationGameCommand(accepted.notificationId(), game));
        }
        expire(source, NotificationType.WIZZ, event.completedAt());
    }

    /**
     * Salle annulée : l'invitation est supprimée (le client ferme sa modale), la relance expire.
     */
    @EventHandler
    public void on(RoomEvent.RoomCancelledEvent event) {
        NotificationSourceIdentifier source = room(event.roomId());
        delete(source, NotificationType.CHALLENGE_RECEIVED, event.cancelledAt());
        expire(source, NotificationType.WIZZ, event.cancelledAt());
    }

    @EventHandler
    public void on(RoomEvent.RoomExpiredEvent event) {
        expireActionable(room(event.roomId()), event.expiredAt());
    }

    @EventHandler
    public void on(RoomEvent.RoomFailedEvent event) {
        expire(room(event.roomId()), NotificationType.WIZZ, event.failedAt());
    }

    /**
     * Filet : la purge suit normalement un état terminal déjà traité.
     */
    @EventHandler
    public void on(RoomEvent.RoomPurgedEvent event) {
        expireActionable(room(event.roomId()), event.purgedAt());
    }

    // =====================================================================

    private void expireActionable(NotificationSourceIdentifier source, Instant at) {
        expire(source, NotificationType.CHALLENGE_RECEIVED, at);
        expire(source, NotificationType.WIZZ, at);
    }

    private void expire(NotificationSourceIdentifier source, NotificationType type, Instant at) {
        for (Notification notification : notifications.findBySource(source, type)) {
            commands.send(new NotificationCommand.ExpireNotificationCommand(notification.notificationId(), at));
        }
    }

    private void delete(NotificationSourceIdentifier source, NotificationType type, Instant at) {
        for (Notification notification : notifications.findBySource(source, type)) {
            commands.send(new NotificationCommand.DeleteNotificationCommand(
                    notification.notificationId(),
                    notification.recipientId(),
                    at));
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
                        @Nullable Instant expiresAt,
                        Instant createdAt) {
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
                        expiresAt,
                        createdAt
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
