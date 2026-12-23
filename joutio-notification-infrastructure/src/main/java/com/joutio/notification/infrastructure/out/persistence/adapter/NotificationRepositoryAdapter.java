package com.joutio.notification.infrastructure.out.persistence.adapter;

import com.joutio.microservice.core.domain.model.search.FilterOperator;
import com.joutio.microservice.core.domain.model.search.SortDirection;
import com.joutio.microservice.core.infrastructure.adapter.AnnotationSearchableEntity;
import com.joutio.microservice.core.infrastructure.adapter.JpaSearchAdapter;
import com.joutio.microservice.core.infrastructure.in.api.request.FilterRequest;
import com.joutio.microservice.core.infrastructure.in.api.request.SearchRequest;
import com.joutio.microservice.core.infrastructure.in.api.request.SortRequest;
import com.joutio.microservice.core.infrastructure.in.api.response.SearchResponse;
import com.joutio.notification.application.port.out.NotificationRepositoryPort;
import com.joutio.notification.domain.identifier.GameIdentifier;
import com.joutio.notification.domain.identifier.NotificationIdentifier;
import com.joutio.notification.domain.identifier.NotificationSourceIdentifier;
import com.joutio.notification.domain.identifier.PlayerIdentifier;
import com.joutio.notification.domain.identifier.TopicIdentifier;
import com.joutio.notification.domain.model.NotificationType;
import com.joutio.notification.domain.model.TopicUnpublishReason;
import com.joutio.notification.domain.query.Notification;
import com.joutio.notification.infrastructure.out.persistence.entity.NotificationJpaEntity;
import com.joutio.notification.infrastructure.out.persistence.repository.NotificationJpaRepository;
import org.jmolecules.architecture.hexagonal.SecondaryAdapter;
import org.jspecify.annotations.Nullable;
import org.springframework.stereotype.Component;
import org.springframework.transaction.annotation.Transactional;

import java.util.ArrayList;
import java.util.List;
import java.util.Optional;

@Component
@SecondaryAdapter
public class NotificationRepositoryAdapter implements NotificationRepositoryPort {

    private static final SortRequest NEWEST_FIRST = new SortRequest("createdAt", SortDirection.DESC);

    private final NotificationJpaRepository notifications;
    private final JpaSearchAdapter<NotificationJpaEntity> search;

    public NotificationRepositoryAdapter(NotificationJpaRepository notifications) {
        this.notifications = notifications;
        this.search = new JpaSearchAdapter<>(
                notifications,
                new AnnotationSearchableEntity(NotificationJpaEntity.class));
    }

    @Override
    @Transactional
    public void save(Notification notification) {
        notifications.save(toEntity(notification));
    }

    @Override
    @Transactional
    public void delete(NotificationIdentifier notificationId) {
        notifications.deleteById(notificationId.value());
    }

    @Override
    @Transactional
    public void deleteAll() {
        notifications.deleteAll();
    }

    @Override
    @Transactional(readOnly = true)
    public Optional<Notification> find(NotificationIdentifier notificationId) {
        return notifications.findById(notificationId.value()).map(NotificationRepositoryAdapter::toNotification);
    }

    @Override
    @Transactional(readOnly = true)
    public boolean exists(NotificationIdentifier notificationId) {
        return notifications.existsById(notificationId.value());
    }

    @Override
    @Transactional(readOnly = true)
    public List<Notification> findBySource(NotificationSourceIdentifier sourceId, NotificationType type) {
        return toNotifications(notifications.findBySourceIdAndType(sourceId.value(), type.name()));
    }

    /** Le destinataire s'ajoute aux filtres demandés ; sans tri, la plus récente d'abord. */
    @Override
    @Transactional(readOnly = true)
    public SearchResponse<Notification> search(PlayerIdentifier recipientId, SearchRequest request) {
        List<FilterRequest> filters = new ArrayList<>();
        if (request.filters() != null) {
            filters.addAll(request.filters());
        }
        filters.add(new FilterRequest("recipientId", FilterOperator.EQUALS, recipientId.value(), null, null));
        List<SortRequest> sorts = request.sorts();
        if (sorts == null || sorts.isEmpty()) {
            sorts = List.of(NEWEST_FIRST);
        }
        SearchRequest scoped = new SearchRequest(request.query(), filters, sorts, request.page());
        return search.findAll(scoped).map(NotificationRepositoryAdapter::toNotification);
    }

    @Override
    @Transactional(readOnly = true)
    public List<Notification> findByRecipient(PlayerIdentifier recipientId) {
        return toNotifications(notifications.findByRecipientId(recipientId.value()));
    }

    @Override
    @Transactional(readOnly = true)
    public List<Notification> findUnread(PlayerIdentifier recipientId) {
        return toNotifications(notifications.findByRecipientIdAndUnreadTrue(recipientId.value()));
    }

    @Override
    @Transactional(readOnly = true)
    public List<Notification> findByActor(PlayerIdentifier actorId) {
        return toNotifications(notifications.findByActorId(actorId.value()));
    }

    @Override
    @Transactional(readOnly = true)
    public int countUnread(PlayerIdentifier recipientId) {
        return Math.toIntExact(notifications.countByRecipientIdAndUnreadTrue(recipientId.value()));
    }

    @Override
    @Transactional
    public void deleteByRecipient(PlayerIdentifier recipientId) {
        notifications.deleteByRecipientId(recipientId.value());
    }

    @Override
    @Transactional
    public void deleteByActor(PlayerIdentifier actorId) {
        notifications.deleteByActorId(actorId.value());
    }

    private static List<Notification> toNotifications(List<NotificationJpaEntity> entities) {
        List<Notification> result = new ArrayList<>();
        for (NotificationJpaEntity entity : entities) {
            result.add(toNotification(entity));
        }
        return result;
    }

    private static NotificationJpaEntity toEntity(Notification notification) {
        NotificationJpaEntity entity = new NotificationJpaEntity();
        entity.setNotificationId(notification.notificationId().value());
        entity.setRecipientId(notification.recipientId().value());
        entity.setType(notification.type().name());
        entity.setActorId(valueOf(notification.actorId()));
        entity.setSourceId(notification.sourceId().value());
        entity.setTopicId(valueOf(notification.topicId()));
        entity.setGameId(valueOf(notification.gameId()));
        if (notification.topicUnpublishReason() != null) {
            entity.setTopicUnpublishReason(notification.topicUnpublishReason().name());
        }
        entity.setExpiresAt(notification.expiresAt());
        entity.setReadAt(notification.readAt());
        entity.setUnread(notification.unread());
        entity.setCreatedAt(notification.createdAt());
        entity.setVersion(notification.version());
        return entity;
    }

    private static Notification toNotification(NotificationJpaEntity entity) {
        PlayerIdentifier actorId = null;
        if (entity.getActorId() != null) {
            actorId = new PlayerIdentifier(entity.getActorId());
        }
        TopicIdentifier topicId = null;
        if (entity.getTopicId() != null) {
            topicId = new TopicIdentifier(entity.getTopicId());
        }
        GameIdentifier gameId = null;
        if (entity.getGameId() != null) {
            gameId = new GameIdentifier(entity.getGameId());
        }
        TopicUnpublishReason reason = null;
        if (entity.getTopicUnpublishReason() != null) {
            reason = TopicUnpublishReason.valueOf(entity.getTopicUnpublishReason());
        }
        return new Notification(
                new NotificationIdentifier(entity.getNotificationId()),
                new PlayerIdentifier(entity.getRecipientId()),
                NotificationType.valueOf(entity.getType()),
                actorId,
                new NotificationSourceIdentifier(entity.getSourceId()),
                topicId,
                gameId,
                reason,
                entity.getExpiresAt(),
                entity.getReadAt(),
                entity.getCreatedAt(),
                entity.getVersion());
    }

    private static @Nullable String valueOf(@Nullable Object identifier) {
        if (identifier == null) {
            return null;
        }
        return identifier.toString();
    }
}
