package com.joutio.notification.application.handler.event;

import com.joutio.notification.application.service.UnreadNotifications;
import com.joutio.axon.autoconfigure.erasure.AxonEventStoreErasureService;
import com.joutio.identity.domain.event.UserEvent.UserAccountDeletedEvent;
import com.joutio.notification.domain.port.out.ActorPseudonymPort;
import org.axonframework.config.ProcessingGroup;
import org.axonframework.eventhandling.EventHandler;
import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.stereotype.Component;
import org.springframework.transaction.annotation.Transactional;

import java.util.ArrayList;
import java.util.List;

/**
 * Supprime l'inbox et les préférences d'un compte supprimé, les notifications dont il était l'acteur (leur événement
 * porte son pseudonyme) et sa copie de pseudonyme ; le compteur de non-lues des destinataires de ces dernières est
 * réémis.
 */
@Component
@ProcessingGroup("account-deletion-notification")
public class AccountDeletionHandler {

    private final JdbcTemplate jdbcTemplate;
    private final AxonEventStoreErasureService eventStoreErasureService;
    private final ActorPseudonymPort pseudonyms;
    private final UnreadNotifications unread;

    public AccountDeletionHandler(JdbcTemplate jdbcTemplate,
                                  AxonEventStoreErasureService eventStoreErasureService,
                                  ActorPseudonymPort pseudonyms,
                                  UnreadNotifications unread) {
        this.jdbcTemplate = jdbcTemplate;
        this.eventStoreErasureService = eventStoreErasureService;
        this.pseudonyms = pseudonyms;
        this.unread = unread;
    }

    @EventHandler
    @Transactional
    public void on(UserAccountDeletedEvent event) {
        String userId = event.userId();
        List<String> erasedAggregates = new ArrayList<>(jdbcTemplate.queryForList(
                "SELECT notification_id FROM notification_entry WHERE user_id = ? OR actor_id = ?",
                String.class, userId, userId));
        List<String> recipients = jdbcTemplate.queryForList(
                "SELECT DISTINCT user_id FROM notification_entry WHERE actor_id = ? AND user_id <> ?",
                String.class, userId, userId);
        jdbcTemplate.update("DELETE FROM notification_entry WHERE user_id = ? OR actor_id = ?", userId, userId);
        jdbcTemplate.update("DELETE FROM notification_preference_entry WHERE user_id = ?", userId);
        pseudonyms.delete(userId);
        unread.deleted(userId);
        recipients.forEach(unread::changed);
        erasedAggregates.add(userId); // agrégat de préférences : identifiant = userId
        eventStoreErasureService.eraseAggregates(erasedAggregates);
    }
}
