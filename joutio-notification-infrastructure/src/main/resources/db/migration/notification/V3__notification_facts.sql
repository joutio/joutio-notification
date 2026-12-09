-- ADR 0004 : les notifications émettent des faits, la boîte devient une projection recomptée et les préférences un
-- record par joueur. L'event store change de forme : la base repart de zéro, les read models sont vidés et rejoués.

TRUNCATE public.notification_entry,
    public.notification_inbox,
    public.actor_pseudonym;

-- Notification : destinataire nommé, motif d'un sujet dépublié, drapeau de non-lue (filtre et compteur).
-- L'identifiant tiré de la source suffit à l'idempotence (une relance ou une dépublication en crée une par
-- occurrence).
DROP INDEX public.uq_notification_source;
DROP INDEX public.idx_notification_user;
DROP INDEX public.idx_notification_unread;
ALTER TABLE public.notification_entry RENAME COLUMN user_id TO recipient_id;
ALTER TABLE public.notification_entry ALTER COLUMN source_id SET NOT NULL;
ALTER TABLE public.notification_entry
    ADD COLUMN topic_unpublish_reason character varying(40),
    ADD COLUMN unread boolean NOT NULL;
CREATE INDEX idx_notification_recipient ON public.notification_entry (recipient_id, created_at);
CREATE INDEX idx_notification_source ON public.notification_entry (source_id, type);
CREATE INDEX idx_notification_actor ON public.notification_entry (actor_id);

ALTER TABLE public.notification_inbox RENAME COLUMN user_id TO recipient_id;
COMMENT ON TABLE public.notification_inbox IS 'Boîte d''un joueur : notifications non lues, recomptées par la projection';
COMMENT ON COLUMN public.notification_inbox.version IS 'Version de la ligne, +1 à chaque recompte qui change';

ALTER TABLE public.actor_pseudonym RENAME COLUMN user_id TO player_id;

-- Préférences : un record par joueur, les catégories coupées.
DROP TABLE public.notification_preference_entry;
CREATE TABLE public.notification_preferences (
    player_id character varying(255) PRIMARY KEY,
    disabled jsonb NOT NULL,
    version bigint NOT NULL
);
COMMENT ON COLUMN public.notification_preferences.version IS 'Séquence du dernier fait de NotificationPreferenceAggregate appliqué';
