package com.joutio.notification.application.handler.event;

import com.joutio.axon.autoconfigure.erasure.AxonEventStoreErasureService;
import com.joutio.identity.domain.event.UserEvent;
import com.joutio.notification.application.port.out.ActorPseudonymPort;
import com.joutio.notification.application.port.out.NotificationInboxRepositoryPort;
import com.joutio.notification.application.port.out.NotificationPreferencesRepositoryPort;
import com.joutio.notification.application.port.out.NotificationRepositoryPort;
import com.joutio.notification.application.port.out.PushDeliveryRepositoryPort;
import com.joutio.notification.application.port.out.PushDeviceRepositoryPort;
import com.joutio.notification.application.service.NotificationInboxCounter;
import com.joutio.notification.domain.identifier.NotificationPreferenceIdentifier;
import com.joutio.notification.domain.identifier.PlayerIdentifier;
import com.joutio.notification.domain.query.Notification;
import org.axonframework.config.ProcessingGroup;
import org.axonframework.eventhandling.EventHandler;
import org.springframework.stereotype.Component;
import org.springframework.transaction.annotation.Transactional;

import java.util.ArrayList;
import java.util.LinkedHashSet;
import java.util.List;
import java.util.Set;

/**
 * Efface ce qui touche un compte supprimé : ses notifications, sa boîte, ses préférences, ses appareils et leurs
 * livraisons push, sa copie de pseudonyme et
 * les notifications dont il était l'acteur, puis leurs agrégats dans l'event store. Les boîtes des autres
 * destinataires de ces notifications sont recomptées.
 */
@Component
@ProcessingGroup("account-deletion-notification")
public class AccountDeletionHandler {

    private final NotificationRepositoryPort notifications;
    private final NotificationInboxRepositoryPort inboxes;
    private final NotificationPreferencesRepositoryPort preferences;
    private final PushDeviceRepositoryPort pushDevices;
    private final PushDeliveryRepositoryPort pushDeliveries;
    private final ActorPseudonymPort pseudonyms;
    private final NotificationInboxCounter inboxCounter;
    private final AxonEventStoreErasureService eventStoreErasure;

    public AccountDeletionHandler(NotificationRepositoryPort notifications,
                                  NotificationInboxRepositoryPort inboxes,
                                  NotificationPreferencesRepositoryPort preferences,
                                  PushDeviceRepositoryPort pushDevices,
                                  PushDeliveryRepositoryPort pushDeliveries,
                                  ActorPseudonymPort pseudonyms,
                                  NotificationInboxCounter inboxCounter,
                                  AxonEventStoreErasureService eventStoreErasure) {
        this.notifications = notifications;
        this.inboxes = inboxes;
        this.preferences = preferences;
        this.pushDevices = pushDevices;
        this.pushDeliveries = pushDeliveries;
        this.pseudonyms = pseudonyms;
        this.inboxCounter = inboxCounter;
        this.eventStoreErasure = eventStoreErasure;
    }

    @EventHandler
    @Transactional
    public void on(UserEvent.UserAccountDeletedEvent event) {
        PlayerIdentifier player = new PlayerIdentifier(event.userId().value());
        List<String> erasedAggregates = new ArrayList<>();
        for (Notification received : notifications.findByRecipient(player)) {
            erasedAggregates.add(received.notificationId().value());
        }
        Set<PlayerIdentifier> otherRecipients = new LinkedHashSet<>();
        for (Notification acted : notifications.findByActor(player)) {
            erasedAggregates.add(acted.notificationId().value());
            if (!acted.recipientId().equals(player)) {
                otherRecipients.add(acted.recipientId());
            }
        }
        notifications.deleteByRecipient(player);
        notifications.deleteByActor(player);
        inboxes.delete(player);
        preferences.delete(player);
        pushDevices.deleteByPlayer(player);
        pushDeliveries.deleteByRecipient(player);
        pseudonyms.delete(player);
        for (PlayerIdentifier recipient : otherRecipients) {
            inboxCounter.recount(recipient);
        }
        erasedAggregates.add(NotificationPreferenceIdentifier.of(player).value());
        eventStoreErasure.eraseAggregates(erasedAggregates);
    }
}
