package com.joutio.notification.infrastructure.out.persistence.entity;

import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.Id;
import jakarta.persistence.Table;
import lombok.Getter;
import lombok.Setter;

import java.time.Instant;

/** Read model d'un appareil inscrit au push ({@code PushDevice}) : l'installation d'un joueur. */
@Getter
@Setter
@Entity
@Table(name = "push_device")
public class PushDeviceJpaEntity {

    /** {@code joueur:installation}. */
    @Id
    @Column(name = "id", nullable = false)
    private String id;

    @Column(name = "player_id", nullable = false)
    private String playerId;

    @Column(name = "installation_id", nullable = false)
    private String installationId;

    @Column(name = "token", nullable = false)
    private String token;

    @Column(name = "platform", nullable = false)
    private String platform;

    @Column(name = "registered_at", nullable = false)
    private Instant registeredAt;
}
