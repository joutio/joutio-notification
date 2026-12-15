package com.joutio.notification.infrastructure.out.persistence.repository;

import com.joutio.notification.infrastructure.out.persistence.entity.PushDeliveryJpaEntity;
import jakarta.persistence.LockModeType;
import jakarta.persistence.QueryHint;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Lock;
import org.springframework.data.jpa.repository.QueryHints;

import java.time.Instant;
import java.util.List;
import java.util.Optional;

public interface PushDeliveryJpaRepository extends JpaRepository<PushDeliveryJpaEntity, String> {

    /** La prochaine livraison due, verrouillée ; une ligne déjà verrouillée par une autre réplique est sautée. */
    @Lock(LockModeType.PESSIMISTIC_WRITE)
    @QueryHints(@QueryHint(name = "jakarta.persistence.lock.timeout", value = "-2"))
    Optional<PushDeliveryJpaEntity> findFirstByDoneFalseAndNextAtLessThanEqualOrderByNextAtAsc(Instant now);

    List<PushDeliveryJpaEntity> findByNotificationIdAndTicketIsNull(String notificationId);

    void deleteByRecipientId(String recipientId);

    void deleteByCreatedAtBefore(Instant before);
}
