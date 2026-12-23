-- Schéma de joutio-notification : migrations compressées à la remise à zéro de la prod (2026-12-23).
-- Tables Axon (V0) fournies par le SDK. Une évolution ajoute une migration V2, V3…

CREATE TABLE actor_pseudonym (
    player_id character varying(255) NOT NULL,
    pseudonym character varying(255) NOT NULL
);

CREATE TABLE notification_entry (
    notification_id character varying(255) NOT NULL,
    recipient_id character varying(255) NOT NULL,
    type character varying(40) NOT NULL,
    actor_id character varying(255),
    source_id character varying(255) NOT NULL,
    topic_id character varying(255),
    game_id character varying(255),
    expires_at timestamp without time zone,
    read_at timestamp without time zone,
    created_at timestamp without time zone NOT NULL,
    version bigint NOT NULL,
    topic_unpublish_reason character varying(40),
    unread boolean NOT NULL
);

CREATE TABLE notification_inbox (
    recipient_id character varying(255) NOT NULL,
    unread integer NOT NULL,
    version bigint NOT NULL
);

CREATE TABLE notification_preferences (
    player_id character varying(255) NOT NULL,
    disabled jsonb NOT NULL,
    version bigint NOT NULL
);

CREATE TABLE push_delivery (
    id character varying(255) NOT NULL,
    notification_id character varying(255) NOT NULL,
    recipient_id character varying(255) NOT NULL,
    installation_id character varying(64) NOT NULL,
    token character varying(255) NOT NULL,
    type character varying(40) NOT NULL,
    source_id character varying(255) NOT NULL,
    game_id character varying(255),
    expires_at timestamp with time zone NOT NULL,
    ticket character varying(255),
    attempts integer NOT NULL,
    next_at timestamp with time zone NOT NULL,
    done boolean NOT NULL,
    created_at timestamp with time zone NOT NULL
);

CREATE TABLE push_device (
    id character varying(255) NOT NULL,
    player_id character varying(255) NOT NULL,
    installation_id character varying(64) NOT NULL,
    token character varying(255) NOT NULL,
    platform character varying(10) NOT NULL,
    registered_at timestamp with time zone NOT NULL
);

ALTER TABLE actor_pseudonym
    ADD CONSTRAINT actor_pseudonym_pkey PRIMARY KEY (player_id);

ALTER TABLE notification_entry
    ADD CONSTRAINT notification_entry_pkey PRIMARY KEY (notification_id);

ALTER TABLE notification_inbox
    ADD CONSTRAINT notification_inbox_pkey PRIMARY KEY (recipient_id);

ALTER TABLE notification_preferences
    ADD CONSTRAINT notification_preferences_pkey PRIMARY KEY (player_id);

ALTER TABLE push_delivery
    ADD CONSTRAINT push_delivery_pkey PRIMARY KEY (id);

ALTER TABLE push_device
    ADD CONSTRAINT push_device_pkey PRIMARY KEY (id);

CREATE INDEX idx_notification_actor ON notification_entry USING btree (actor_id);

CREATE INDEX idx_notification_recipient ON notification_entry USING btree (recipient_id, created_at);

CREATE INDEX idx_notification_source ON notification_entry USING btree (source_id, type);

CREATE INDEX idx_push_delivery_created ON push_delivery USING btree (created_at);

CREATE INDEX idx_push_delivery_due ON push_delivery USING btree (next_at) WHERE (NOT done);

CREATE INDEX idx_push_delivery_notification ON push_delivery USING btree (notification_id);

CREATE INDEX idx_push_delivery_recipient ON push_delivery USING btree (recipient_id);

CREATE INDEX idx_push_device_installation ON push_device USING btree (installation_id);

CREATE INDEX idx_push_device_player ON push_device USING btree (player_id);

CREATE INDEX idx_push_device_token ON push_device USING btree (token);
