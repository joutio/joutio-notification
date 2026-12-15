-- Push Expo repris du BFF : les appareils inscrits (portés par NotificationPreferenceAggregate, projetés ici) et la
-- file durable des livraisons, partagée par les répliques.

CREATE TABLE public.push_device (
    id character varying(255) PRIMARY KEY,
    player_id character varying(255) NOT NULL,
    installation_id character varying(64) NOT NULL,
    token character varying(255) NOT NULL,
    platform character varying(10) NOT NULL,
    registered_at timestamp with time zone NOT NULL
);
CREATE INDEX idx_push_device_player ON public.push_device (player_id);
CREATE INDEX idx_push_device_installation ON public.push_device (installation_id);
CREATE INDEX idx_push_device_token ON public.push_device (token);
COMMENT ON COLUMN public.push_device.id IS 'joueur:installation';

CREATE TABLE public.push_delivery (
    id character varying(255) PRIMARY KEY,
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
CREATE INDEX idx_push_delivery_due ON public.push_delivery (next_at) WHERE NOT done;
CREATE INDEX idx_push_delivery_notification ON public.push_delivery (notification_id);
CREATE INDEX idx_push_delivery_recipient ON public.push_delivery (recipient_id);
CREATE INDEX idx_push_delivery_created ON public.push_delivery (created_at);
COMMENT ON COLUMN public.push_delivery.id IS 'notification:installation';
COMMENT ON COLUMN public.push_delivery.next_at IS 'Prochaine échéance : essai, reçu, ou fin de la réservation d''une réplique';
