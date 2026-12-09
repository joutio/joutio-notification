package com.joutio.notification.infrastructure.out.persistence.entity;

import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.Id;
import jakarta.persistence.Table;
import lombok.Getter;
import lombok.Setter;

/** Read model de la boîte d'un joueur ({@code NotificationInbox}). */
@Getter
@Setter
@Entity
@Table(name = "notification_inbox")
public class NotificationInboxJpaEntity {

    @Id
    @Column(name = "recipient_id", nullable = false)
    private String recipientId;

    @Column(name = "unread", nullable = false)
    private int unread;

    @Column(name = "version", nullable = false)
    private long version;
}
