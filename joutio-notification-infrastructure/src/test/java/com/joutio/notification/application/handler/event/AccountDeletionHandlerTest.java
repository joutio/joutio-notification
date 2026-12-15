package com.joutio.notification.application.handler.event;

import com.joutio.axon.autoconfigure.erasure.AxonEventStoreErasureService;
import com.joutio.identity.domain.event.UserEvent;
import com.joutio.identity.domain.identifier.AccountDeletionIdentifier;
import com.joutio.identity.domain.identifier.UserIdentifier;
import com.joutio.notification.application.service.NotificationInboxCounter;
import com.joutio.notification.domain.identifier.NotificationIdentifier;
import com.joutio.notification.domain.identifier.NotificationSourceIdentifier;
import com.joutio.notification.domain.identifier.PlayerIdentifier;
import com.joutio.notification.domain.model.NotificationType;
import com.joutio.notification.domain.port.out.ActorPseudonymPort;
import com.joutio.notification.domain.port.out.NotificationInboxRepositoryPort;
import com.joutio.notification.domain.port.out.NotificationPreferencesRepositoryPort;
import com.joutio.notification.domain.port.out.NotificationRepositoryPort;
import com.joutio.notification.domain.port.out.PushDeliveryRepositoryPort;
import com.joutio.notification.domain.port.out.PushDeviceRepositoryPort;
import com.joutio.notification.domain.query.Notification;
import org.junit.jupiter.api.Test;

import java.time.Instant;
import java.util.List;

import static org.assertj.core.api.Assertions.assertThat;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.never;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

class AccountDeletionHandlerTest {

    private static final Instant AT = Instant.parse("2026-12-03T10:00:00Z");
    private static final PlayerIdentifier BOB = new PlayerIdentifier("bob");
    private static final PlayerIdentifier ALICE = new PlayerIdentifier("alice");

    private final NotificationRepositoryPort notifications = mock(NotificationRepositoryPort.class);
    private final NotificationInboxRepositoryPort inboxes = mock(NotificationInboxRepositoryPort.class);
    private final NotificationPreferencesRepositoryPort preferences = mock(NotificationPreferencesRepositoryPort.class);
    private final PushDeviceRepositoryPort pushDevices = mock(PushDeviceRepositoryPort.class);
    private final PushDeliveryRepositoryPort pushDeliveries = mock(PushDeliveryRepositoryPort.class);
    private final ActorPseudonymPort pseudonyms = mock(ActorPseudonymPort.class);
    private final NotificationInboxCounter counter = mock(NotificationInboxCounter.class);
    private final AxonEventStoreErasureService erasure = mock(AxonEventStoreErasureService.class);
    private final AccountDeletionHandler handler =
            new AccountDeletionHandler(
                    notifications,
                    inboxes,
                    preferences,
                    pushDevices,
                    pushDeliveries,
                    pseudonyms,
                    counter,
                    erasure);

    @Test
    void erasesEverythingOfTheAccount_andRecountsTheOtherInboxes() {
        // Alice est supprimée : elle a reçu n1, et suivi Bob (n2, dont elle est l'actrice).
        when(notifications.findByRecipient(ALICE)).thenReturn(List.of(new Notification(
                new NotificationIdentifier("n1"),
                ALICE,
                NotificationType.FOLLOW,
                ALICE,
                new NotificationSourceIdentifier("alice"),
                null,
                null,
                null,
                null,
                AT,
                AT,
                0)));
        when(notifications.findByActor(ALICE)).thenReturn(List.of(new Notification(
                new NotificationIdentifier("n2"),
                BOB,
                NotificationType.FOLLOW,
                ALICE,
                new NotificationSourceIdentifier("alice"),
                null,
                null,
                null,
                null,
                null,
                AT,
                0)));

        handler.on(new UserEvent.UserAccountDeletedEvent(
                new UserIdentifier("alice"),
                new AccountDeletionIdentifier("deletion-1"),
                AT));

        verify(notifications).deleteByRecipient(ALICE);
        verify(pushDevices).deleteByPlayer(ALICE);
        verify(pushDeliveries).deleteByRecipient(ALICE);
        verify(notifications).deleteByActor(ALICE);
        verify(inboxes).delete(ALICE);
        verify(preferences).delete(ALICE);
        verify(pseudonyms).delete(ALICE);
        verify(counter).recount(BOB);
        verify(erasure).eraseAggregates(List.of("n1", "n2", "notification-preference:alice"));
    }
}
