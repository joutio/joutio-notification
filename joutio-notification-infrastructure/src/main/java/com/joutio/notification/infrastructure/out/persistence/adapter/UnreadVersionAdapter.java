package com.joutio.notification.infrastructure.out.persistence.adapter;

import com.joutio.notification.domain.port.out.UnreadVersionPort;
import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.stereotype.Component;

import java.util.List;

/** Compteur {@code unread_notifications_version} : upsert qui verrouille la ligne du joueur. */
@Component
public class UnreadVersionAdapter implements UnreadVersionPort {

    private final JdbcTemplate jdbcTemplate;

    public UnreadVersionAdapter(JdbcTemplate jdbcTemplate) {
        this.jdbcTemplate = jdbcTemplate;
    }

    @Override
    public long increment(String userId) {
        Long version = jdbcTemplate.queryForObject("""
                INSERT INTO unread_notifications_version (user_id, version) VALUES (?, 1)
                ON CONFLICT (user_id) DO UPDATE SET version = unread_notifications_version.version + 1
                RETURNING version
                """, Long.class, userId);
        return version == null ? 0 : version;
    }

    @Override
    public long current(String userId) {
        List<Long> versions = jdbcTemplate.queryForList(
                "SELECT version FROM unread_notifications_version WHERE user_id = ?", Long.class, userId);
        return versions.isEmpty() ? 0 : versions.getFirst();
    }

    @Override
    public void delete(String userId) {
        jdbcTemplate.update("DELETE FROM unread_notifications_version WHERE user_id = ?", userId);
    }
}
