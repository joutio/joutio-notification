package com.joutio.notification.domain.model;

import java.time.Duration;
import java.util.Set;

/** Règles de livraison du push. */
public final class PushRules {

    /** Seules les invitations et les appels d'un joueur absent partent en push. */
    public static final Set<NotificationType> PUSHED_TYPES =
            Set.of(NotificationType.CHALLENGE_RECEIVED, NotificationType.WIZZ);

    /** Échéance d'une notification sans échéance propre. */
    public static final Duration DEFAULT_TIME_TO_LIVE = Duration.ofHours(1);

    /** Réservation d'une livraison par une réplique. */
    public static final Duration CLAIM_LEASE = Duration.ofSeconds(60);

    /** Essais par étape (envoi, puis reçu). */
    public static final int MAX_ATTEMPTS = 5;

    /** Délai avant de demander le reçu d'un envoi accepté. */
    public static final Duration RECEIPT_DELAY = Duration.ofMinutes(15);

    /** Livraisons traitées par passage. */
    public static final int BATCH_SIZE = 50;

    /** Conservation du journal des livraisons. */
    public static final Duration RETENTION = Duration.ofDays(7);

    private PushRules() {
    }

    /** Attente avant le nouvel essai : 5 s, doublée à chaque essai. */
    public static Duration backoff(int attempts) {
        return Duration.ofSeconds(5L << attempts);
    }
}
