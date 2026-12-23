package com.joutio.notification.application.service;

import com.joutio.notification.application.port.out.NotificationPreferencesRepositoryPort;
import com.joutio.notification.application.port.out.PushDeliveryRepositoryPort;
import com.joutio.notification.application.port.out.PushDeviceRepositoryPort;
import com.joutio.notification.application.port.out.PushSenderPort;
import com.joutio.notification.domain.command.PushDeviceCommand.UnregisterPushDeviceCommand;
import com.joutio.notification.domain.event.NotificationEvent.NotificationCreatedEvent;
import com.joutio.notification.domain.identifier.GameIdentifier;
import com.joutio.notification.domain.identifier.InstallationIdentifier;
import com.joutio.notification.domain.identifier.NotificationIdentifier;
import com.joutio.notification.domain.identifier.NotificationSourceIdentifier;
import com.joutio.notification.domain.identifier.PlayerIdentifier;
import com.joutio.notification.domain.identifier.PushDeliveryIdentifier;
import com.joutio.notification.domain.model.ActorSnapshot;
import com.joutio.notification.domain.model.DisabledCategories;
import com.joutio.notification.domain.model.NotificationCategory;
import com.joutio.notification.domain.model.NotificationType;
import com.joutio.notification.domain.model.PushDelivery;
import com.joutio.notification.domain.model.PushDevice;
import com.joutio.notification.domain.model.PushOutcome;
import com.joutio.notification.domain.model.PushOutcomeStatus;
import com.joutio.notification.domain.model.PushPlatform;
import com.joutio.notification.domain.model.PushToken;
import com.joutio.notification.domain.query.NotificationPreferences;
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
import static org.mockito.ArgumentMatchers.eq;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.never;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.verifyNoInteractions;
import static org.mockito.Mockito.when;

class PushDeliveryServiceTest {

    private static final PlayerIdentifier PLAYER = new PlayerIdentifier("player-1");
    private static final InstallationIdentifier PHONE = new InstallationIdentifier("installation-0001");
    private static final PushToken TOKEN = new PushToken("ExponentPushToken[abc]");
    private static final PushDeliveryIdentifier DELIVERY = new PushDeliveryIdentifier("n:installation-0001");

    private final PushDeviceRepositoryPort devices = mock(PushDeviceRepositoryPort.class);
    private final PushDeliveryRepositoryPort deliveries = mock(PushDeliveryRepositoryPort.class);
    private final NotificationPreferencesRepositoryPort preferences = mock(NotificationPreferencesRepositoryPort.class);
    private final PushSenderPort sender = mock(PushSenderPort.class);
    private final CommandGateway commands = mock(CommandGateway.class);
    private final PushDeliveryService service =
            new PushDeliveryService(devices, deliveries, preferences, sender, commands, true);

    private final Instant registeredAt = Instant.now().minusSeconds(600);

    @BeforeEach
    void phoneRegistered() {
        PushDevice phone = new PushDevice(PLAYER, PHONE, TOKEN, PushPlatform.IOS, registeredAt);
        when(devices.findByPlayer(PLAYER)).thenReturn(List.of(phone));
        when(devices.find(PLAYER, PHONE)).thenReturn(Optional.of(phone));
        when(preferences.find(PLAYER)).thenReturn(Optional.empty());
    }

    private static NotificationCreatedEvent created(NotificationType type, Instant expiresAt) {
        return new NotificationCreatedEvent(
                new NotificationIdentifier("n"),
                PLAYER,
                type,
                new ActorSnapshot(new PlayerIdentifier("actor"), null),
                new NotificationSourceIdentifier("room-1"),
                null,
                null,
                null,
                expiresAt,
                Instant.now());
    }

    private PushDelivery delivery(NotificationType type, GameIdentifier gameId, String ticket, int attempts, Instant expiresAt) {
        return new PushDelivery(
                DELIVERY,
                new NotificationIdentifier("n"),
                PLAYER,
                PHONE,
                TOKEN,
                type,
                new NotificationSourceIdentifier("room-1"),
                gameId,
                expiresAt,
                ticket,
                attempts,
                Instant.now().minusSeconds(60));
    }

    private PushDelivery wizz(String ticket, int attempts, Instant expiresAt) {
        return delivery(NotificationType.WIZZ, null, ticket, attempts, expiresAt);
    }

    private void claimed(PushDelivery delivery) {
        when(deliveries.claim(any(), any())).thenReturn(Optional.of(delivery), Optional.empty());
    }

    private void disabled(NotificationCategory... categories) {
        when(preferences.find(PLAYER)).thenReturn(Optional.of(
                new NotificationPreferences(PLAYER, new DisabledCategories(Set.of(categories)), 1)));
    }

    @Test
    void onlyLiveChallengesAndWizzAreEnqueued() {
        service.enqueue(created(NotificationType.FOLLOW, Instant.now().plusSeconds(60)));
        service.enqueue(created(NotificationType.WIZZ, Instant.now().minusSeconds(1)));
        verifyNoInteractions(deliveries);

        service.enqueue(created(NotificationType.CHALLENGE_RECEIVED, Instant.now().plusSeconds(60)));

        ArgumentCaptor<PushDelivery> queued = ArgumentCaptor.forClass(PushDelivery.class);
        verify(deliveries).enqueue(queued.capture());
        assertThat(queued.getValue().deliveryId()).isEqualTo(DELIVERY);
        assertThat(queued.getValue().token()).isEqualTo(TOKEN);
    }

    @Test
    void deviceRegisteredAfterTheNotificationIsSkipped() {
        PushDevice late = new PushDevice(PLAYER, PHONE, TOKEN, PushPlatform.IOS, Instant.now().plusSeconds(60));
        when(devices.findByPlayer(PLAYER)).thenReturn(List.of(late));

        service.enqueue(created(NotificationType.WIZZ, Instant.now().plusSeconds(60)));

        verifyNoInteractions(deliveries);
    }

    @Test
    void disabledChannel_neitherEnqueuesNorDrains() {
        PushDeliveryService off = new PushDeliveryService(devices, deliveries, preferences, sender, commands, false);

        off.enqueue(created(NotificationType.WIZZ, Instant.now().plusSeconds(60)));
        off.drain();

        verifyNoInteractions(deliveries, sender);
    }

    @Test
    void acceptedTicketIsKeptForTheReceipt() {
        PushDelivery wizz = wizz(null, 1, Instant.now().plusSeconds(60));
        claimed(wizz);
        when(sender.send(wizz)).thenReturn(PushOutcome.accepted("ticket"));

        service.drain();

        verify(deliveries).sent(eq(DELIVERY), eq("ticket"), any());
    }

    @Test
    void rotatedOrReassignedInstallationIsNeverSent() {
        claimed(wizz(null, 1, Instant.now().plusSeconds(60)));
        when(devices.find(PLAYER, PHONE)).thenReturn(Optional.empty());

        service.drain();

        verifyNoInteractions(sender);
        verify(deliveries).finish(DELIVERY);
    }

    @Test
    void expiredInvitationIsNeverSent() {
        claimed(wizz(null, 1, Instant.now().minusSeconds(1)));

        service.drain();

        verifyNoInteractions(sender);
        verify(deliveries).finish(DELIVERY);
    }

    @Test
    void roomPreferenceIsReadBeforeSending() {
        claimed(wizz(null, 1, Instant.now().plusSeconds(60)));
        disabled(NotificationCategory.ROOM);

        service.drain();

        verifyNoInteractions(sender);
        verify(deliveries).finish(DELIVERY);
    }

    @Test
    void rematchPreferenceOnlyStopsRematches() {
        PushDelivery rematch = delivery(
                NotificationType.CHALLENGE_RECEIVED, new GameIdentifier("game-1"), null, 1, Instant.now().plusSeconds(60));
        claimed(rematch);
        disabled(NotificationCategory.REMATCH);

        service.drain();

        verifyNoInteractions(sender);
    }

    @Test
    void rematchPreferenceDoesNotStopAPlainChallenge() {
        PushDelivery challenge = delivery(NotificationType.CHALLENGE_RECEIVED, null, null, 1, Instant.now().plusSeconds(60));
        claimed(challenge);
        disabled(NotificationCategory.REMATCH);
        when(sender.send(challenge)).thenReturn(PushOutcome.accepted("ticket"));

        service.drain();

        verify(sender).send(challenge);
    }

    @Test
    void invalidTokenInAReceipt_unregistersTheDevice_evenAfterExpiration() {
        claimed(wizz("ticket", 1, Instant.now().minusSeconds(60)));
        when(sender.receipt("ticket")).thenReturn(PushOutcome.of(PushOutcomeStatus.INVALID_TOKEN));

        service.drain();

        ArgumentCaptor<UnregisterPushDeviceCommand> command = ArgumentCaptor.forClass(UnregisterPushDeviceCommand.class);
        verify(commands).send(command.capture());
        assertThat(command.getValue().installationId()).isEqualTo(PHONE);
        verify(deliveries).finish(DELIVERY);
    }

    @Test
    void recoveredLeaseCannotSendPastTheAttemptLimit() {
        claimed(wizz(null, 6, Instant.now().plusSeconds(60)));

        service.drain();

        verifyNoInteractions(sender);
        verify(deliveries).finish(DELIVERY);
    }

    @Test
    void transientFailureRetries_thenStopsAtTheLimit() {
        PushDelivery first = wizz(null, 1, Instant.now().plusSeconds(60));
        claimed(first);
        when(sender.send(first)).thenReturn(PushOutcome.of(PushOutcomeStatus.RETRY));
        service.drain();
        verify(deliveries).retry(eq(DELIVERY), any());
        verify(deliveries, never()).finish(DELIVERY);

        PushDelivery last = wizz(null, 5, Instant.now().plusSeconds(60));
        claimed(last);
        when(sender.send(last)).thenReturn(PushOutcome.of(PushOutcomeStatus.RETRY));
        service.drain();
        verify(deliveries).finish(DELIVERY);
    }
}
