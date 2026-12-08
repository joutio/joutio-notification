-- Joutio notification — records du domaine servis tels quels (ADR 0002, avenant du 2026-12-03) : version = séquence
-- de l'événement de l'agrégat, compteur de non-lues en agrégat (NotificationInboxAggregate).

-- Notification : la séquence de son dernier événement (schéma Axon V0, appliqué avant).
ALTER TABLE public.notification_entry ADD COLUMN version bigint NOT NULL DEFAULT 0;
UPDATE public.notification_entry n SET version = e.sequence
FROM (SELECT aggregate_identifier, max(sequence_number) AS sequence
      FROM public.domain_event_entry GROUP BY aggregate_identifier) e
WHERE e.aggregate_identifier = n.notification_id;
ALTER TABLE public.notification_entry ALTER COLUMN version DROP DEFAULT;

COMMENT ON COLUMN public.notification_entry.version IS 'Séquence du dernier événement de NotificationAggregate appliqué';

-- Un signalement est anonyme : le record servi ne garde jamais son acteur.
UPDATE public.notification_entry SET actor_id = NULL WHERE type = 'QUESTION_REPORTED';

-- La boîte d'un joueur (NotificationInboxAggregate) : ressource notification-inbox, remplace
-- unread_notifications_version. Part vide : les non-lues antérieures ne sont pas comptées.
DROP TABLE public.unread_notifications_version;

CREATE TABLE public.notification_inbox (
    user_id character varying(255) PRIMARY KEY,
    unread integer NOT NULL,
    version bigint NOT NULL
);

COMMENT ON TABLE public.notification_inbox IS 'Boîte d''un joueur (NotificationInboxAggregate) : nombre de notifications non lues';
COMMENT ON COLUMN public.notification_inbox.version IS 'Séquence du dernier événement de la boîte appliqué';
