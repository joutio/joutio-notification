package com.joutio.notification.infrastructure.out.persistence.entity;

import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.Id;
import jakarta.persistence.Table;
import lombok.Getter;
import lombok.Setter;
import org.hibernate.annotations.JdbcTypeCode;
import org.hibernate.type.SqlTypes;

import java.util.List;

/** Read model des préférences d'un joueur ({@code NotificationPreferences}) : les catégories coupées. */
@Getter
@Setter
@Entity
@Table(name = "notification_preferences")
public class NotificationPreferencesJpaEntity {

    @Id
    @Column(name = "player_id", nullable = false)
    private String playerId;

    @JdbcTypeCode(SqlTypes.JSON)
    @Column(name = "disabled", nullable = false)
    private List<String> disabled;

    @Column(name = "version", nullable = false)
    private long version;
}
