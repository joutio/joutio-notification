package com.joutio.notification.infrastructure.out.persistence.entity;

import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.Id;
import jakarta.persistence.Table;
import lombok.Getter;
import lombok.Setter;

import java.time.Instant;

/** Une livraison push en file ({@code PushDelivery}), réservée par une réplique jusqu'à {@code nextAt}. */
@Getter
@Setter
@Entity
@Table(name = "push_delivery")
public class PushDeliveryJpaEntity {

    @Id
    @Column(name = "id", nullable = false)
    private String id;

    @Column(name = "notification_id", nullable = false)
    private String notificationId;

    @Column(name = "recipient_id", nullable = false)
    private String recipientId;

    @Column(name = "installation_id", nullable = false)
    private String installationId;

    @Column(name = "token", nullable = false)
    private String token;

    @Column(name = "type", nullable = false)
    private String type;

    @Column(name = "source_id", nullable = false)
    private String sourceId;

    @Column(name = "game_id")
    private String gameId;

    @Column(name = "expires_at", nullable = false)
    private Instant expiresAt;

    @Column(name = "ticket")
    private String ticket;

    @Column(name = "attempts", nullable = false)
    private int attempts;

    @Column(name = "next_at", nullable = false)
    private Instant nextAt;

    @Column(name = "done", nullable = false)
    private boolean done;

    @Column(name = "created_at", nullable = false)
    private Instant createdAt;
}
