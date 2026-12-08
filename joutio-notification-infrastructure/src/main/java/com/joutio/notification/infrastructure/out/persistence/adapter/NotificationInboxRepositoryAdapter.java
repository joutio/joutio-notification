package com.joutio.notification.infrastructure.out.persistence.adapter;

import com.joutio.notification.domain.model.NotificationInbox;
import com.joutio.notification.domain.port.out.NotificationInboxRepositoryPort;
import com.joutio.notification.infrastructure.out.persistence.entity.NotificationInboxEntity;
import com.joutio.notification.infrastructure.out.persistence.repository.NotificationInboxJpaRepository;
import org.springframework.stereotype.Component;

import java.util.Optional;

@Component
public class NotificationInboxRepositoryAdapter implements NotificationInboxRepositoryPort {

    private final NotificationInboxJpaRepository inboxes;

    public NotificationInboxRepositoryAdapter(NotificationInboxJpaRepository inboxes) {
        this.inboxes = inboxes;
    }

    @Override
    public void save(NotificationInbox inbox) {
        NotificationInboxEntity entity = new NotificationInboxEntity();
        entity.setUserId(inbox.userId());
        entity.setUnread(inbox.unread());
        entity.setVersion(inbox.version());
        inboxes.save(entity);
    }

    @Override
    public Optional<NotificationInbox> find(String userId) {
        return inboxes.findById(userId)
                .map(entity -> new NotificationInbox(entity.getUserId(), entity.getUnread(), entity.getVersion()));
    }
}
