package com.joutio.notification.domain.port.out;

import com.joutio.notification.domain.model.Notification;
import com.joutio.notification.domain.model.NotificationPage;
import com.joutio.notification.domain.model.NotificationType;

import java.util.List;
import java.util.Optional;

/** Port sortant du read model « inbox ». */
public interface NotificationRepositoryPort {

    void save(Notification notification);

    /** Hard delete de la notification (projection de l'événement de suppression). */
    void deleteById(String notificationId);

    /** Notifications d'une source pour un type donné (ex. invitations d'une salle). */
    List<Notification> findBySourceIdAndType(String sourceId, NotificationType type);

    Optional<Notification> findById(String notificationId);

    boolean existsById(String notificationId);

    NotificationPage page(String userId, boolean unreadOnly, int page, int size);

    List<String> findUnreadIds(String userId);

    /** Tous les identifiants de notifications du joueur (lues et non lues). */
    List<String> findAllIds(String userId);
}
