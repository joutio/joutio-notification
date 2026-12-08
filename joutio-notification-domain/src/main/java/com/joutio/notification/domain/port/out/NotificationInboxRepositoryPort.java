package com.joutio.notification.domain.port.out;

import com.joutio.notification.domain.model.NotificationInbox;

import java.util.Optional;

/** Port sortant - read model des boîtes ({@code notification_inbox}). */
public interface NotificationInboxRepositoryPort {

    void save(NotificationInbox inbox);

    Optional<NotificationInbox> find(String userId);
}
