package com.joutio.notification.application.port.out;

import com.joutio.notification.domain.identifier.NotificationIdentifier;
import com.joutio.notification.domain.identifier.PlayerIdentifier;
import com.joutio.notification.domain.identifier.PushDeliveryIdentifier;
import com.joutio.notification.domain.model.PushDelivery;
import org.jmolecules.architecture.hexagonal.SecondaryPort;

import java.time.Instant;
import java.util.Optional;

/** File durable des livraisons push ({@code push_delivery}), partagée par les répliques. */
@SecondaryPort
public interface PushDeliveryRepositoryPort {

    /** Met en file, sauf si cette livraison existe déjà. */
    void enqueue(PushDelivery delivery);

    /** Réserve la prochaine livraison due jusqu'à {@code leasedUntil}, et compte l'essai. */
    Optional<PushDelivery> claim(Instant now, Instant leasedUntil);

    void finish(PushDeliveryIdentifier deliveryId);

    void retry(PushDeliveryIdentifier deliveryId, Instant nextAt);

    /** Envoi accepté : le reçu sera demandé à {@code checkAt}, essais remis à zéro. */
    void sent(PushDeliveryIdentifier deliveryId, String ticket, Instant checkAt);

    /** Abandonne les livraisons pas encore envoyées d'une notification supprimée. */
    void cancel(NotificationIdentifier notificationId);

    void deleteByRecipient(PlayerIdentifier recipientId);

    void purgeCreatedBefore(Instant before);
}
