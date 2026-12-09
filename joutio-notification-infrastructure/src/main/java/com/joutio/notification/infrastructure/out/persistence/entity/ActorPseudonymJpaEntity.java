package com.joutio.notification.infrastructure.out.persistence.entity;

import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.Id;
import jakarta.persistence.Table;
import lombok.Getter;
import lombok.Setter;

/** Copie locale du pseudonyme d'un joueur (player), pour le texte du push. */
@Getter
@Setter
@Entity
@Table(name = "actor_pseudonym")
public class ActorPseudonymJpaEntity {

    @Id
    @Column(name = "player_id", nullable = false)
    private String playerId;

    @Column(name = "pseudonym", nullable = false)
    private String pseudonym;
}
