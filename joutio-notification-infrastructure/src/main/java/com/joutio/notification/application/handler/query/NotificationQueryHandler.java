package com.joutio.notification.application.handler.query;

import com.joutio.notification.domain.model.Notification;
import com.joutio.notification.domain.model.NotificationCategory;
import com.joutio.notification.domain.model.NotificationInbox;
import com.joutio.notification.domain.model.NotificationPage;
import com.joutio.notification.domain.model.NotificationPreference;
import com.joutio.notification.domain.port.out.NotificationInboxRepositoryPort;
import com.joutio.notification.domain.port.out.NotificationPreferenceRepositoryPort;
import com.joutio.notification.domain.port.out.NotificationRepositoryPort;
import com.joutio.notification.domain.query.NotificationQuery;
import org.axonframework.queryhandling.QueryHandler;
import org.jspecify.annotations.Nullable;
import org.springframework.stereotype.Component;

import java.time.Instant;
import java.util.ArrayList;
import java.util.List;
import java.util.Map;
import java.util.function.Function;
import java.util.stream.Collectors;

@Component
public class NotificationQueryHandler {

    private final NotificationRepositoryPort notificationRepository;
    private final NotificationInboxRepositoryPort inboxRepository;
    private final NotificationPreferenceRepositoryPort preferenceRepository;

    public NotificationQueryHandler(NotificationRepositoryPort notificationRepository,
                                    NotificationInboxRepositoryPort inboxRepository,
                                    NotificationPreferenceRepositoryPort preferenceRepository) {
        this.notificationRepository = notificationRepository;
        this.inboxRepository = inboxRepository;
        this.preferenceRepository = preferenceRepository;
    }

    @QueryHandler
    public NotificationPage handle(NotificationQuery.GetNotificationsQuery query) {
        return notificationRepository.page(query.userId(), query.unreadOnly(), query.page(), query.size());
    }

    /** La notification telle que stockée, seulement pour son destinataire. */
    @QueryHandler
    public @Nullable Notification handle(NotificationQuery.GetNotificationQuery query) {
        return notificationRepository.findById(query.notificationId())
                .filter(notification -> notification.userId().equals(query.userId()))
                .orElse(null);
    }

    @QueryHandler
    public NotificationInbox handle(NotificationQuery.GetNotificationInboxQuery query) {
        return inboxRepository.find(query.userId()).orElseGet(() -> NotificationInbox.empty(query.userId()));
    }

    /** Toutes les catégories sont renvoyées : défaut activé si aucune préférence enregistrée. */
    @QueryHandler
    public List<NotificationPreference> handle(NotificationQuery.GetNotificationPreferencesQuery query) {
        Map<NotificationCategory, NotificationPreference> stored = preferenceRepository
                .findByUserId(query.userId()).stream()
                .collect(Collectors.toMap(NotificationPreference::category, Function.identity()));
        List<NotificationPreference> preferences = new ArrayList<>();
        for (NotificationCategory category : NotificationCategory.values()) {
            NotificationPreference preference = stored.get(category);
            preferences.add(preference != null
                    ? preference
                    : new NotificationPreference(query.userId(), category, true, Instant.EPOCH));
        }
        return preferences;
    }
}
