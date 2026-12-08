package com.joutio.notification.application.handler.event;

import com.joutio.axon.autoconfigure.erasure.AxonEventStoreErasureService;
import com.joutio.identity.domain.event.UserEvent.UserAccountDeletedEvent;
import com.joutio.notification.domain.command.NotificationInboxCommand.CountUnreadNotificationCommand;
import com.joutio.notification.infrastructure.out.persistence.adapter.ActorPseudonymAdapter;
import org.axonframework.commandhandling.gateway.CommandGateway;
import org.flywaydb.core.Flyway;
import org.junit.jupiter.api.BeforeAll;
import org.junit.jupiter.api.Test;
import org.mockito.ArgumentCaptor;
import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.jdbc.datasource.DriverManagerDataSource;
import org.testcontainers.containers.PostgreSQLContainer;
import org.testcontainers.junit.jupiter.Container;
import org.testcontainers.junit.jupiter.Testcontainers;

import javax.sql.DataSource;
import java.time.Instant;
import java.util.List;
import java.util.Set;
import java.util.TreeSet;
import java.util.regex.Matcher;
import java.util.regex.Pattern;

import static org.assertj.core.api.Assertions.assertThat;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.verifyNoMoreInteractions;

/**
 * Suppression du compte sur le vrai schéma du service (schéma Axon compris) : chaque table qui porte un
 * {@code user_id} est purgée, et une table absente du schéma fait échouer le test.
 */
@Testcontainers
class AccountDeletionHandlerTest {

    @Container
    static final PostgreSQLContainer<?> POSTGRES = new PostgreSQLContainer<>("postgres:17-alpine");

    private static final Pattern DELETE = Pattern.compile("DELETE FROM (\\w+) WHERE user_id = \\?.*");
    private static final Instant AT = Instant.parse("2026-12-03T10:00:00Z");

    private static DataSource dataSource;

    @BeforeAll
    static void schema() {
        dataSource = new DriverManagerDataSource(POSTGRES.getJdbcUrl(), POSTGRES.getUsername(), POSTGRES.getPassword());
        migrate("1");
        // Avant la V2 : une notification de signalement lue (trois événements), avec son acteur.
        JdbcTemplate jdbc = new JdbcTemplate(dataSource);
        jdbc.update("""
                INSERT INTO notification_entry (notification_id, user_id, type, actor_id, read_at, created_at)
                VALUES ('legacy', 'u9', 'QUESTION_REPORTED', 'reporter', now(), now())""");
        for (int sequence = 0; sequence < 3; sequence++) {
            jdbc.update("""
                    INSERT INTO domain_event_entry (global_index, event_identifier, payload, payload_type, time_stamp,
                                                    aggregate_identifier, sequence_number, type)
                    VALUES (?, ?, '\\x00', 'event', '2026-12-01T10:00:00Z', 'legacy', ?, 'NotificationAggregate')""",
                    sequence + 1, "event-" + sequence, sequence);
        }
        migrate(null);
    }

    private static void migrate(String target) {
        var configuration = Flyway.configure().dataSource(dataSource)
                .locations("classpath:db/migration/axon", "classpath:db/migration/notification");
        (target == null ? configuration : configuration.target(target)).load().migrate();
    }

    @Test
    void purgesEveryUserTable_andUncountsTheUnreadNotificationsItActedIn() {
        Set<String> purged = new TreeSet<>();
        JdbcTemplate recording = new JdbcTemplate(dataSource) {
            @Override
            public int update(String sql, Object... args) {
                Matcher table = DELETE.matcher(sql);
                if (table.matches()) purged.add(table.group(1));
                return super.update(sql, args);
            }
        };
        JdbcTemplate jdbc = new JdbcTemplate(dataSource);
        jdbc.update("""
                INSERT INTO notification_entry (notification_id, user_id, type, actor_id, read_at, created_at, version)
                VALUES ('n1', 'u1', 'FOLLOW', 'u2', NULL, now(), 0),
                       ('n2', 'u2', 'FOLLOW', 'u1', NULL, now(), 0),
                       ('n3', 'u3', 'FOLLOW', 'u1', now(), now(), 1),
                       ('n4', 'u2', 'FOLLOW', 'u3', NULL, now(), 0)""");
        jdbc.update("INSERT INTO notification_preference_entry VALUES ('u1', 'ROOM', false, now())");
        jdbc.update("INSERT INTO notification_inbox VALUES ('u1', 1, 0), ('u2', 2, 1)");
        jdbc.update("INSERT INTO actor_pseudonym VALUES ('u1', 'Nadia')");
        AxonEventStoreErasureService erasure = mock(AxonEventStoreErasureService.class);
        CommandGateway commands = mock(CommandGateway.class);

        new AccountDeletionHandler(recording, erasure, new ActorPseudonymAdapter(recording), commands)
                .on(new UserAccountDeletedEvent("u1", "d1", AT, null));

        List<String> userTables = jdbc.queryForList("""
                SELECT table_name FROM information_schema.columns
                WHERE table_schema = 'public' AND column_name = 'user_id'""", String.class);
        assertThat(purged).containsExactlyInAnyOrderElementsOf(userTables);
        assertThat(jdbc.queryForList("SELECT notification_id FROM notification_entry WHERE user_id <> 'u9'",
                String.class)).containsExactly("n4");
        assertThat(jdbc.queryForList("SELECT user_id FROM notification_inbox", String.class)).containsExactly("u2");
        ArgumentCaptor<List<String>> erased = ArgumentCaptor.captor();
        verify(erasure).eraseAggregates(erased.capture());
        assertThat(erased.getValue()).containsExactlyInAnyOrder("n1", "n2", "n3", "u1", "inbox:u1");
        // u2 ne compte plus la notification non lue dont u1 était l'acteur ; celle de u3 était déjà lue.
        verify(commands).send(CountUnreadNotificationCommand.of("u2", "n2", false, AT));
        verifyNoMoreInteractions(commands);
    }

    @Test
    void migration_versionsEachNotificationAtItsLastSequence_andForgetsTheReporter() {
        JdbcTemplate jdbc = new JdbcTemplate(dataSource);
        assertThat(jdbc.queryForMap("SELECT version, actor_id FROM notification_entry WHERE notification_id = 'legacy'"))
                .containsEntry("version", 2L)
                .containsEntry("actor_id", null);
        assertThat(jdbc.queryForObject("""
                SELECT count(*) FROM information_schema.tables
                WHERE table_schema = 'public' AND table_name = 'unread_notifications_version'""", Long.class))
                .isZero();
    }
}
