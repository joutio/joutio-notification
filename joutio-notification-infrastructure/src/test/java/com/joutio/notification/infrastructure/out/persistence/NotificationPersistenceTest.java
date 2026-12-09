package com.joutio.notification.infrastructure.out.persistence;

import com.joutio.microservice.core.domain.model.search.FilterOperator;
import com.joutio.microservice.core.infrastructure.in.api.request.FilterRequest;
import com.joutio.microservice.core.infrastructure.in.api.request.PageRequest;
import com.joutio.microservice.core.infrastructure.in.api.request.SearchRequest;
import com.joutio.microservice.core.infrastructure.in.api.response.SearchResponse;
import com.joutio.notification.domain.identifier.NotificationIdentifier;
import com.joutio.notification.domain.identifier.NotificationSourceIdentifier;
import com.joutio.notification.domain.identifier.PlayerIdentifier;
import com.joutio.notification.domain.identifier.TopicIdentifier;
import com.joutio.notification.domain.model.ActorPseudonym;
import com.joutio.notification.domain.model.DisabledCategories;
import com.joutio.notification.domain.model.NotificationCategory;
import com.joutio.notification.domain.model.NotificationType;
import com.joutio.notification.domain.model.TopicUnpublishReason;
import com.joutio.notification.domain.query.Notification;
import com.joutio.notification.domain.query.NotificationInbox;
import com.joutio.notification.domain.query.NotificationPreferences;
import com.joutio.notification.infrastructure.out.persistence.adapter.ActorPseudonymAdapter;
import com.joutio.notification.infrastructure.out.persistence.adapter.NotificationInboxRepositoryAdapter;
import com.joutio.notification.infrastructure.out.persistence.adapter.NotificationPreferencesRepositoryAdapter;
import com.joutio.notification.infrastructure.out.persistence.adapter.NotificationRepositoryAdapter;
import com.joutio.notification.infrastructure.out.persistence.entity.NotificationJpaEntity;
import com.joutio.notification.infrastructure.out.persistence.repository.NotificationJpaRepository;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.autoconfigure.domain.EntityScan;
import org.springframework.boot.test.autoconfigure.jdbc.AutoConfigureTestDatabase;
import org.springframework.boot.test.autoconfigure.orm.jpa.DataJpaTest;
import org.springframework.context.annotation.Configuration;
import org.springframework.context.annotation.Import;
import org.springframework.data.jpa.repository.config.EnableJpaRepositories;
import org.springframework.test.context.ContextConfiguration;
import org.springframework.test.context.DynamicPropertyRegistry;
import org.springframework.test.context.DynamicPropertySource;
import org.testcontainers.containers.PostgreSQLContainer;
import org.testcontainers.junit.jupiter.Container;
import org.testcontainers.junit.jupiter.Testcontainers;
import java.time.Instant;
import java.time.LocalDate;
import java.util.List;
import static org.assertj.core.api.Assertions.assertThat;

import java.time.Instant;
import java.util.List;

/** Les adaptateurs sur le vrai schéma : mapping validé par Hibernate, aller-retour de chaque record, recherche. */
@Testcontainers
@DataJpaTest(properties = {
        "spring.flyway.locations=classpath:db/migration/notification,classpath:db/migration/axon",
        "spring.jpa.hibernate.ddl-auto=validate"
})
@AutoConfigureTestDatabase(replace = AutoConfigureTestDatabase.Replace.NONE)
@ContextConfiguration(classes = NotificationPersistenceTest.Persistence.class)
class NotificationPersistenceTest {

    @Configuration
    @EntityScan(basePackageClasses = NotificationJpaEntity.class)
    @EnableJpaRepositories(basePackageClasses = NotificationJpaRepository.class)
    @Import({NotificationRepositoryAdapter.class, NotificationInboxRepositoryAdapter.class,
            NotificationPreferencesRepositoryAdapter.class, ActorPseudonymAdapter.class})
    static class Persistence {
    }

    @Container
    static final PostgreSQLContainer<?> POSTGRES = new PostgreSQLContainer<>("postgres:17-alpine");

    @DynamicPropertySource
    static void database(DynamicPropertyRegistry registry) {
        registry.add("spring.datasource.url", POSTGRES::getJdbcUrl);
        registry.add("spring.datasource.username", POSTGRES::getUsername);
        registry.add("spring.datasource.password", POSTGRES::getPassword);
    }

    private static final Instant AT = Instant.parse("2026-12-01T10:00:00Z");
    private static final PlayerIdentifier BOB = new PlayerIdentifier("bob");
    private static final PlayerIdentifier ALICE = new PlayerIdentifier("alice");

    @Autowired
    private NotificationRepositoryAdapter notifications;
    @Autowired
    private NotificationInboxRepositoryAdapter inboxes;
    @Autowired
    private NotificationPreferencesRepositoryAdapter preferences;
    @Autowired
    private ActorPseudonymAdapter pseudonyms;

    private static Notification notification(String id, PlayerIdentifier recipient, Instant createdAt, boolean read) {
        Instant readAt = null;
        if (read) {
            readAt = createdAt;
        }
        return new Notification(
                new NotificationIdentifier(id),
                recipient,
                NotificationType.TOPIC_UNPUBLISHED,
                ALICE,
                new NotificationSourceIdentifier("topic-1"),
                new TopicIdentifier("topic-1"),
                null,
                TopicUnpublishReason.NOT_ENOUGH_QUESTIONS,
                null,
                readAt,
                createdAt,
                3);
    }

    @Test
    void notifications_roundTrip_andAreSearchedForTheirRecipientOnly() {
        Notification older = notification("n1", BOB, AT, false);
        Notification newer = notification("n2", BOB, AT.plusSeconds(60), true);
        Notification other = notification("n3", ALICE, AT, false);
        notifications.save(older);
        notifications.save(newer);
        notifications.save(other);

        assertThat(notifications.find(older.notificationId())).contains(older);
        assertThat(notifications.countUnread(BOB)).isEqualTo(1);
        assertThat(notifications.findBySource(new NotificationSourceIdentifier("topic-1"), NotificationType.TOPIC_UNPUBLISHED))
                .hasSize(3);

        SearchResponse<Notification> all = notifications.search(BOB, new SearchRequest(null, null, new PageRequest(0, 10)));
        assertThat(all.content()).containsExactly(newer, older);

        FilterRequest unread = new FilterRequest("unread", FilterOperator.EQUALS, true, null, null);
        SearchResponse<Notification> unreadOnly =
                notifications.search(BOB, new SearchRequest(List.of(unread), null, new PageRequest(0, 10)));
        assertThat(unreadOnly.content()).containsExactly(older);
    }

    @Test
    void notifications_areDeletedByRecipientAndByActor() {
        notifications.save(notification("n1", BOB, AT, false));
        notifications.save(notification("n2", ALICE, AT, false));

        notifications.deleteByActor(ALICE);

        assertThat(notifications.findByRecipient(BOB)).isEmpty();
        assertThat(notifications.findByRecipient(ALICE)).isEmpty();
    }

    @Test
    void inboxPreferencesAndPseudonyms_roundTrip() {
        NotificationInbox inbox = new NotificationInbox(BOB, 2, 5);
        inboxes.save(inbox);
        assertThat(inboxes.find(BOB)).contains(inbox);

        NotificationPreferences saved = new NotificationPreferences(
                BOB,
                DisabledCategories.none().with(NotificationCategory.ROOM).with(NotificationCategory.FOLLOW),
                1);
        preferences.save(saved);
        assertThat(preferences.find(BOB)).contains(saved);

        pseudonyms.save(ALICE, new ActorPseudonym("Alice"));
        assertThat(pseudonyms.find(ALICE)).contains(new ActorPseudonym("Alice"));
        pseudonyms.delete(ALICE);
        assertThat(pseudonyms.find(ALICE)).isEmpty();
    }
}
