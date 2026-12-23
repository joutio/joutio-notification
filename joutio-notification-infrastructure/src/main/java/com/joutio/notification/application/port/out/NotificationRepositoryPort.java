package com.joutio.notification.application.port.out;

import com.joutio.microservice.core.infrastructure.in.api.request.SearchRequest;
import com.joutio.microservice.core.infrastructure.in.api.response.SearchResponse;
import com.joutio.notification.domain.identifier.NotificationIdentifier;
import com.joutio.notification.domain.identifier.NotificationSourceIdentifier;
import com.joutio.notification.domain.identifier.PlayerIdentifier;
import com.joutio.notification.domain.model.NotificationType;
import com.joutio.notification.domain.query.Notification;
import org.jmolecules.architecture.hexagonal.SecondaryPort;

import java.util.List;
import java.util.Optional;

/** Read model des notifications ({@code notification_entry}). */
@SecondaryPort
public interface NotificationRepositoryPort {

    void save(Notification notification);

    void delete(NotificationIdentifier notificationId);

    Optional<Notification> find(NotificationIdentifier notificationId);

    boolean exists(NotificationIdentifier notificationId);

    /** Les notifications d'une source pour un type (invitations d'une salle…). */
    List<Notification> findBySource(NotificationSourceIdentifier sourceId, NotificationType type);

    /** Les notifications du destinataire, filtrées et triées par la requête ; le destinataire est imposé. */
    SearchResponse<Notification> search(PlayerIdentifier recipientId, SearchRequest request);

    List<Notification> findByRecipient(PlayerIdentifier recipientId);

    List<Notification> findUnread(PlayerIdentifier recipientId);

    /** Les notifications dont le joueur est l'acteur. */
    List<Notification> findByActor(PlayerIdentifier actorId);

    int countUnread(PlayerIdentifier recipientId);

    void deleteByRecipient(PlayerIdentifier recipientId);

    void deleteByActor(PlayerIdentifier actorId);

    /** Remise à zéro de la projection. */
    void deleteAll();
}
