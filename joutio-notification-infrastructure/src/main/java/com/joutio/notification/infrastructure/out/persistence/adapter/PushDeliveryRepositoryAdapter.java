package com.joutio.notification.infrastructure.out.persistence.adapter;

import com.joutio.notification.application.port.out.PushDeliveryRepositoryPort;
import com.joutio.notification.domain.identifier.GameIdentifier;
import com.joutio.notification.domain.identifier.InstallationIdentifier;
import com.joutio.notification.domain.identifier.NotificationIdentifier;
import com.joutio.notification.domain.identifier.NotificationSourceIdentifier;
import com.joutio.notification.domain.identifier.PlayerIdentifier;
import com.joutio.notification.domain.identifier.PushDeliveryIdentifier;
import com.joutio.notification.domain.model.NotificationType;
import com.joutio.notification.domain.model.PushDelivery;
import com.joutio.notification.domain.model.PushToken;
import com.joutio.notification.infrastructure.out.persistence.entity.PushDeliveryJpaEntity;
import com.joutio.notification.infrastructure.out.persistence.repository.PushDeliveryJpaRepository;
import org.jmolecules.architecture.hexagonal.SecondaryAdapter;
import org.springframework.stereotype.Component;
import org.springframework.transaction.annotation.Transactional;

import java.time.Instant;
import java.util.Optional;

@Component
@SecondaryAdapter
public class PushDeliveryRepositoryAdapter implements PushDeliveryRepositoryPort {

    private final PushDeliveryJpaRepository deliveries;

    public PushDeliveryRepositoryAdapter(PushDeliveryJpaRepository deliveries) {
        this.deliveries = deliveries;
    }

    @Override
    @Transactional
    public void enqueue(PushDelivery delivery) {
        if (deliveries.existsById(delivery.deliveryId().value())) {
            return;
        }
        PushDeliveryJpaEntity entity = new PushDeliveryJpaEntity();
        entity.setId(delivery.deliveryId().value());
        entity.setNotificationId(delivery.notificationId().value());
        entity.setRecipientId(delivery.recipientId().value());
        entity.setInstallationId(delivery.installationId().value());
        entity.setToken(delivery.token().value());
        entity.setType(delivery.type().name());
        entity.setSourceId(delivery.sourceId().value());
        if (delivery.gameId() != null) {
            entity.setGameId(delivery.gameId().value());
        }
        entity.setExpiresAt(delivery.expiresAt());
        entity.setTicket(delivery.ticket());
        entity.setAttempts(delivery.attempts());
        entity.setNextAt(delivery.createdAt());
        entity.setDone(false);
        entity.setCreatedAt(delivery.createdAt());
        deliveries.save(entity);
    }

    @Override
    @Transactional
    public Optional<PushDelivery> claim(Instant now, Instant leasedUntil) {
        return deliveries.findFirstByDoneFalseAndNextAtLessThanEqualOrderByNextAtAsc(now).map(entity -> {
            entity.setNextAt(leasedUntil);
            entity.setAttempts(entity.getAttempts() + 1);
            return toDelivery(entity);
        });
    }

    @Override
    @Transactional
    public void finish(PushDeliveryIdentifier deliveryId) {
        deliveries.findById(deliveryId.value()).ifPresent(entity -> entity.setDone(true));
    }

    @Override
    @Transactional
    public void retry(PushDeliveryIdentifier deliveryId, Instant nextAt) {
        deliveries.findById(deliveryId.value()).ifPresent(entity -> entity.setNextAt(nextAt));
    }

    @Override
    @Transactional
    public void sent(PushDeliveryIdentifier deliveryId, String ticket, Instant checkAt) {
        deliveries.findById(deliveryId.value()).ifPresent(entity -> {
            entity.setTicket(ticket);
            entity.setAttempts(0);
            entity.setNextAt(checkAt);
        });
    }

    @Override
    @Transactional
    public void cancel(NotificationIdentifier notificationId) {
        for (PushDeliveryJpaEntity entity : deliveries.findByNotificationIdAndTicketIsNull(notificationId.value())) {
            entity.setDone(true);
        }
    }

    @Override
    @Transactional
    public void deleteByRecipient(PlayerIdentifier recipientId) {
        deliveries.deleteByRecipientId(recipientId.value());
    }

    @Override
    @Transactional
    public void purgeCreatedBefore(Instant before) {
        deliveries.deleteByCreatedAtBefore(before);
    }

    private static PushDelivery toDelivery(PushDeliveryJpaEntity entity) {
        GameIdentifier gameId = null;
        if (entity.getGameId() != null) {
            gameId = new GameIdentifier(entity.getGameId());
        }
        return new PushDelivery(
                new PushDeliveryIdentifier(entity.getId()),
                new NotificationIdentifier(entity.getNotificationId()),
                new PlayerIdentifier(entity.getRecipientId()),
                new InstallationIdentifier(entity.getInstallationId()),
                new PushToken(entity.getToken()),
                NotificationType.valueOf(entity.getType()),
                new NotificationSourceIdentifier(entity.getSourceId()),
                gameId,
                entity.getExpiresAt(),
                entity.getTicket(),
                entity.getAttempts(),
                entity.getCreatedAt());
    }
}
