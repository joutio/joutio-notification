-- Joutio notification : schéma initial.

-- Inbox par joueur : une entrée par notification, lue ou non.
CREATE TABLE notification_entry (
    notification_id character varying(255) PRIMARY KEY,
    user_id character varying(255) NOT NULL,
    type character varying(40) NOT NULL,
    actor_id character varying(255),
    source_id character varying(255),
    topic_id character varying(255),
    game_id character varying(255),
    expires_at timestamp without time zone,
    read_at timestamp without time zone,
    created_at timestamp without time zone NOT NULL
);

CREATE INDEX idx_notification_user ON notification_entry (user_id, created_at);
CREATE INDEX idx_notification_unread ON notification_entry (user_id, read_at);
-- Idempotence : une seule notification par événement source et destinataire.
CREATE UNIQUE INDEX uq_notification_source ON notification_entry (type, source_id, user_id);

-- Préférences de notification par joueur et catégorie.
CREATE TABLE notification_preference_entry (
    user_id character varying(255) NOT NULL,
    category character varying(40) NOT NULL,
    enabled boolean NOT NULL,
    updated_at timestamp without time zone NOT NULL,
    PRIMARY KEY (user_id, category)
);

-- ADR 0003 : copie locale des pseudonymes (player) pour le texte du push, sans lecture distante.
CREATE TABLE actor_pseudonym (
    user_id character varying(255) PRIMARY KEY,
    pseudonym character varying(255) NOT NULL
);

-- Version de la ressource unread-notifications (ADR 0002), une ligne par joueur.
CREATE TABLE unread_notifications_version (
    user_id character varying(255) PRIMARY KEY,
    version bigint NOT NULL
);
