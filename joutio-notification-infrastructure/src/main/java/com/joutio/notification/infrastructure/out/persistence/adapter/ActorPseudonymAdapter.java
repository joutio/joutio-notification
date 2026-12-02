package com.joutio.notification.infrastructure.out.persistence.adapter;

import com.joutio.notification.domain.port.out.ActorPseudonymPort;
import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.stereotype.Component;

import java.util.Optional;

@Component
public class ActorPseudonymAdapter implements ActorPseudonymPort {

    private final JdbcTemplate jdbcTemplate;

    public ActorPseudonymAdapter(JdbcTemplate jdbcTemplate) {
        this.jdbcTemplate = jdbcTemplate;
    }

    @Override
    public void save(String userId, String pseudonym) {
        jdbcTemplate.update("""
                INSERT INTO actor_pseudonym (user_id, pseudonym) VALUES (?, ?)
                ON CONFLICT (user_id) DO UPDATE SET pseudonym = EXCLUDED.pseudonym""", userId, pseudonym);
    }

    @Override
    public Optional<String> find(String userId) {
        return jdbcTemplate.queryForList("SELECT pseudonym FROM actor_pseudonym WHERE user_id = ?", String.class, userId)
                .stream().findFirst();
    }

    @Override
    public void delete(String userId) {
        jdbcTemplate.update("DELETE FROM actor_pseudonym WHERE user_id = ?", userId);
    }
}
