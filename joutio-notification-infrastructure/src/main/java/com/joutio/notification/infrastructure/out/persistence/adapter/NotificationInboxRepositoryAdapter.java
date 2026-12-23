package com.joutio.notification.infrastructure.out.persistence.adapter;

import com.joutio.notification.application.port.out.NotificationInboxRepositoryPort;
import com.joutio.notification.domain.identifier.PlayerIdentifier;
import com.joutio.notification.domain.query.NotificationInbox;
import com.joutio.notification.infrastructure.out.persistence.entity.NotificationInboxJpaEntity;
import com.joutio.notification.infrastructure.out.persistence.repository.NotificationInboxJpaRepository;
import org.jmolecules.architecture.hexagonal.SecondaryAdapter;
import org.springframework.stereotype.Component;
import org.springframework.transaction.annotation.Transactional;

import java.util.Optional;

@Component
@SecondaryAdapter
public class NotificationInboxRepositoryAdapter implements NotificationInboxRepositoryPort {

    private final NotificationInboxJpaRepository inboxes;

    public NotificationInboxRepositoryAdapter(NotificationInboxJpaRepository inboxes) {
        this.inboxes = inboxes;
    }

    @Override
    @Transactional
    public void save(NotificationInbox inbox) {
        NotificationInboxJpaEntity entity = new NotificationInboxJpaEntity();
        entity.setRecipientId(inbox.recipientId().value());
        entity.setUnread(inbox.unread());
        entity.setVersion(inbox.version());
        inboxes.save(entity);
    }

    @Override
    @Transactional(readOnly = true)
    public Optional<NotificationInbox> find(PlayerIdentifier recipientId) {
        return inboxes.findById(recipientId.value())
                .map(entity -> new NotificationInbox(
                        new PlayerIdentifier(entity.getRecipientId()),
                        entity.getUnread(),
                        entity.getVersion()));
    }

    @Override
    @Transactional
    public void delete(PlayerIdentifier recipientId) {
        inboxes.deleteById(recipientId.value());
    }

    @Override
    @Transactional
    public void deleteAll() {
        inboxes.deleteAll();
    }
}
