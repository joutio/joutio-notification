package com.joutio.notification.application.service;

import com.joutio.notification.application.port.out.NotificationPreferencesRepositoryPort;
import com.joutio.notification.application.port.out.PushDeliveryRepositoryPort;
import com.joutio.notification.application.port.out.PushDeviceRepositoryPort;
import com.joutio.notification.application.port.out.PushSenderPort;
import com.joutio.notification.domain.command.PushDeviceCommand.UnregisterPushDeviceCommand;
import com.joutio.notification.domain.event.NotificationEvent.NotificationCreatedEvent;
import com.joutio.notification.domain.identifier.NotificationIdentifier;
import com.joutio.notification.domain.identifier.PushDeliveryIdentifier;
import com.joutio.notification.domain.model.PushDelivery;
import com.joutio.notification.domain.model.PushDevice;
import com.joutio.notification.domain.model.PushOutcome;
import com.joutio.notification.domain.model.PushRules;
import com.joutio.notification.domain.query.NotificationPreferences;
import org.axonframework.commandhandling.gateway.CommandGateway;
import org.jmolecules.ddd.annotation.Service;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.stereotype.Component;

import java.time.Instant;
import java.util.Optional;

/**
 * Le push des notifications vers les appareils inscrits : une livraison par installation, mise en file à la création
 * de la notification, envoyée puis suivie jusqu'à son reçu par les répliques ({@link #drain()}). La préférence du
 * joueur est relue à l'envoi : coupée entre-temps, elle l'emporte encore.
 */
@Service
@Component
public class PushDeliveryService {

    private static final Logger log = LoggerFactory.getLogger(PushDeliveryService.class);

    private final PushDeviceRepositoryPort devices;
    private final PushDeliveryRepositoryPort deliveries;
    private final NotificationPreferencesRepositoryPort preferences;
    private final PushSenderPort sender;
    private final CommandGateway commands;
    private final boolean enabled;

    public PushDeliveryService(PushDeviceRepositoryPort devices,
                               PushDeliveryRepositoryPort deliveries,
                               NotificationPreferencesRepositoryPort preferences,
                               PushSenderPort sender,
                               CommandGateway commands,
                               @Value("${joutio.push.expo.enabled:false}") boolean enabled) {
        this.devices = devices;
        this.deliveries = deliveries;
        this.preferences = preferences;
        this.sender = sender;
        this.commands = commands;
        this.enabled = enabled;
    }

    /** Une livraison par appareil inscrit avant la notification, pour un type poussé et pas encore échu. */
    public void enqueue(NotificationCreatedEvent event) {
        if (!enabled || !PushRules.PUSHED_TYPES.contains(event.type())) {
            return;
        }
        Instant expiresAt = event.expiresAt();
        if (expiresAt == null) {
            expiresAt = event.createdAt().plus(PushRules.DEFAULT_TIME_TO_LIVE);
        }
        if (!expiresAt.isAfter(Instant.now())) {
            return;
        }
        for (PushDevice device : devices.findByPlayer(event.recipientId())) {
            if (device.registeredAt().isAfter(event.createdAt())) {
                continue;
            }
            deliveries.enqueue(new PushDelivery(
                    PushDeliveryIdentifier.of(event.notificationId(), device.installationId()),
                    event.notificationId(),
                    event.recipientId(),
                    device.installationId(),
                    device.token(),
                    event.type(),
                    event.sourceId(),
                    event.gameId(),
                    expiresAt,
                    null,
                    0,
                    event.createdAt()));
        }
    }

    public void cancel(NotificationIdentifier notificationId) {
        deliveries.cancel(notificationId);
    }

    /** Traite les livraisons dues ; chaque réservation n'en prend qu'une, sur toutes les répliques. */
    public void drain() {
        if (!enabled) {
            return;
        }
        for (int processed = 0; processed < PushRules.BATCH_SIZE; processed++) {
            Instant now = Instant.now();
            Optional<PushDelivery> claimed = deliveries.claim(now, now.plus(PushRules.CLAIM_LEASE));
            if (claimed.isEmpty()) {
                return;
            }
            process(claimed.get(), now);
        }
    }

    public void purge() {
        deliveries.purgeCreatedBefore(Instant.now().minus(PushRules.RETENTION));
    }

    private void process(PushDelivery delivery, Instant now) {
        if (delivery.attempts() > PushRules.MAX_ATTEMPTS) {
            deliveries.finish(delivery.deliveryId());
            return;
        }
        // Le reçu d'un envoi accepté se vérifie encore après l'échéance de la notification.
        if (!delivery.sent() && !sendable(delivery, now)) {
            deliveries.finish(delivery.deliveryId());
            return;
        }
        try {
            PushOutcome outcome = delivery.sent() ? sender.receipt(delivery.ticket()) : sender.send(delivery);
            apply(delivery, outcome, now);
        } catch (RuntimeException error) {
            log.warn("Push delivery {} failed ({})", delivery.deliveryId(), error.getClass().getSimpleName());
            retry(delivery, now);
        }
    }

    /** Pas échue, l'appareil inscrit avec le même jeton depuis avant la notification, la catégorie active. */
    private boolean sendable(PushDelivery delivery, Instant now) {
        if (delivery.expiredAt(now)) {
            return false;
        }
        Optional<PushDevice> device = devices.find(delivery.recipientId(), delivery.installationId());
        boolean sameDevice = device
                .filter(registered -> registered.token().equals(delivery.token()))
                .filter(registered -> !registered.registeredAt().isAfter(delivery.createdAt()))
                .isPresent();
        if (!sameDevice) {
            return false;
        }
        return preferences.find(delivery.recipientId())
                .orElseGet(() -> NotificationPreferences.initial(delivery.recipientId()))
                .enabled(delivery.category());
    }

    private void apply(PushDelivery delivery, PushOutcome outcome, Instant now) {
        switch (outcome.status()) {
            case ACCEPTED -> deliveries.sent(delivery.deliveryId(), outcome.ticket(), now.plus(PushRules.RECEIPT_DELAY));
            case INVALID_TOKEN -> {
                commands.send(UnregisterPushDeviceCommand.of(delivery.recipientId(), delivery.installationId()));
                deliveries.finish(delivery.deliveryId());
            }
            case DELIVERED, REJECTED -> deliveries.finish(delivery.deliveryId());
            case RETRY -> retry(delivery, now);
        }
    }

    private void retry(PushDelivery delivery, Instant now) {
        boolean exhausted = delivery.attempts() >= PushRules.MAX_ATTEMPTS;
        boolean expiredBeforeSending = !delivery.sent() && delivery.expiredAt(now);
        if (exhausted || expiredBeforeSending) {
            deliveries.finish(delivery.deliveryId());
            return;
        }
        deliveries.retry(delivery.deliveryId(), now.plus(PushRules.backoff(delivery.attempts())));
    }
}
