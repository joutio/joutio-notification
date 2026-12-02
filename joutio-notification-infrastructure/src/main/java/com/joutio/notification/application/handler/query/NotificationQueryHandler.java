package com.joutio.notification.application.handler.query;

import com.joutio.notification.application.service.UnreadNotifications;
import com.joutio.notification.domain.model.NotificationPageResponse;
import com.joutio.notification.domain.model.UnreadNotificationsResponse;
import com.joutio.notification.domain.model.NotificationCategory;
import com.joutio.notification.domain.model.NotificationPreference;
import com.joutio.notification.domain.port.out.NotificationPreferenceRepositoryPort;
import com.joutio.notification.domain.port.out.NotificationRepositoryPort;
import com.joutio.notification.domain.query.NotificationQuery;
import org.axonframework.queryhandling.QueryHandler;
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
    private final NotificationPreferenceRepositoryPort preferenceRepository;
    private final UnreadNotifications unread;

    public NotificationQueryHandler(NotificationRepositoryPort notificationRepository,
                                    NotificationPreferenceRepositoryPort preferenceRepository,
                                    UnreadNotifications unread) {
        this.notificationRepository = notificationRepository;
        this.preferenceRepository = preferenceRepository;
        this.unread = unread;
    }

    @QueryHandler
    public NotificationPageResponse handle(NotificationQuery.GetNotificationsQuery query) {
        return NotificationPageResponse.of(notificationRepository.page(
                query.userId(), query.unreadOnly(), query.page(), query.size()), query.page(), query.size());
    }

    @QueryHandler
    public UnreadNotificationsResponse handle(NotificationQuery.GetUnreadNotificationsQuery query) {
        return unread.read(query.userId());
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
