package com.joutio.notification.infrastructure.out.persistence.entity;

import com.joutio.microservice.core.domain.model.search.FieldType;
import com.joutio.microservice.core.domain.model.search.Searchable;
import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.Id;
import jakarta.persistence.Table;
import lombok.Getter;
import lombok.Setter;

import java.time.Instant;

/** Read model d'une notification ({@code Notification}) ; ligne purgée à la suppression. */
@Getter
@Setter
@Entity
@Table(name = "notification_entry")
public class NotificationJpaEntity {

    @Id
    @Column(name = "notification_id", nullable = false)
    private String notificationId;

    @Searchable(type = FieldType.STRING)
    @Column(name = "recipient_id", nullable = false)
    private String recipientId;

    @Searchable(type = FieldType.STRING)
    @Column(name = "type", nullable = false, length = 40)
    private String type;

    @Column(name = "actor_id")
    private String actorId;

    @Column(name = "source_id", nullable = false)
    private String sourceId;

    @Column(name = "topic_id")
    private String topicId;

    @Column(name = "game_id")
    private String gameId;

    @Column(name = "topic_unpublish_reason", length = 40)
    private String topicUnpublishReason;

    @Column(name = "expires_at")
    private Instant expiresAt;

    @Column(name = "read_at")
    private Instant readAt;

    /** Non lue : filtre de la boîte et compteur. */
    @Searchable(type = FieldType.BOOLEAN)
    @Column(name = "unread", nullable = false)
    private boolean unread;

    @Searchable(type = FieldType.DATE)
    @Column(name = "created_at", nullable = false)
    private Instant createdAt;

    @Column(name = "version", nullable = false)
    private long version;
}
