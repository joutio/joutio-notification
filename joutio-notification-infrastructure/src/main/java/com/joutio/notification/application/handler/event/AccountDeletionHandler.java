package com.joutio.notification.application.handler.event;

import com.joutio.axon.autoconfigure.erasure.AxonEventStoreErasureService;
import com.joutio.identity.domain.event.UserEvent.UserAccountDeletedEvent;
import com.joutio.notification.domain.command.NotificationInboxCommand;
import com.joutio.notification.domain.command.NotificationInboxCommand.CountUnreadNotificationCommand;
import com.joutio.notification.domain.port.out.ActorPseudonymPort;
import org.axonframework.commandhandling.gateway.CommandGateway;
import org.axonframework.config.ProcessingGroup;
import org.axonframework.eventhandling.EventHandler;
import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.stereotype.Component;
import org.springframework.transaction.annotation.Transactional;

import java.time.Instant;
import java.util.ArrayList;
import java.util.List;

/**
 * Supprime l'inbox, la boîte et les préférences d'un compte supprimé, les notifications dont il était l'acteur (leur
 * événement porte son pseudonyme) et sa copie de pseudonyme, puis leurs agrégats dans l'event store. Les destinataires
 * de ces notifications ne les comptent plus parmi leurs non-lues (commandes de boîte).
 */
@Component
@ProcessingGroup("account-deletion-notification")
public class AccountDeletionHandler {

    private final JdbcTemplate jdbcTemplate;
    private final AxonEventStoreErasureService eventStoreErasureService;
    private final ActorPseudonymPort pseudonyms;
    private final CommandGateway commands;

    public AccountDeletionHandler(JdbcTemplate jdbcTemplate,
                                  AxonEventStoreErasureService eventStoreErasureService,
                                  ActorPseudonymPort pseudonyms,
                                  CommandGateway commands) {
        this.jdbcTemplate = jdbcTemplate;
        this.eventStoreErasureService = eventStoreErasureService;
        this.pseudonyms = pseudonyms;
        this.commands = commands;
    }

    @EventHandler
    @Transactional
    public void on(UserAccountDeletedEvent event) {
        String userId = event.userId();
        List<String> erasedAggregates = new ArrayList<>(jdbcTemplate.queryForList(
                "SELECT notification_id FROM notification_entry WHERE user_id = ? OR actor_id = ?",
                String.class, userId, userId));
        List<CountUnreadNotificationCommand> uncounted = jdbcTemplate.query("""
                        SELECT user_id, notification_id FROM notification_entry
                        WHERE actor_id = ? AND user_id <> ? AND read_at IS NULL""",
                (row, index) -> CountUnreadNotificationCommand.of(row.getString("user_id"),
                        row.getString("notification_id"), false, event.deletedAt()),
                userId, userId);
        jdbcTemplate.update("DELETE FROM notification_entry WHERE user_id = ? OR actor_id = ?", userId, userId);
        jdbcTemplate.update("DELETE FROM notification_preference_entry WHERE user_id = ?", userId);
        jdbcTemplate.update("DELETE FROM notification_inbox WHERE user_id = ?", userId);
        pseudonyms.delete(userId);
        uncounted.forEach(commands::send);
        erasedAggregates.add(userId); // agrégat de préférences : identifiant = userId
        erasedAggregates.add(NotificationInboxCommand.inboxId(userId));
        eventStoreErasureService.eraseAggregates(erasedAggregates);
    }
}
