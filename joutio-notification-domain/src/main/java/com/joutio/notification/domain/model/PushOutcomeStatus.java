package com.joutio.notification.domain.model;

/** Issue d'un envoi ou d'un reçu push. */
public enum PushOutcomeStatus {
    /** Envoi accepté : le reçu se vérifie plus tard avec le ticket. */
    ACCEPTED,
    /** Reçu : livré. */
    DELIVERED,
    /** Échec passager (limite de débit, erreur du serveur) : nouvel essai. */
    RETRY,
    /** L'appareil n'est plus inscrit : son jeton est retiré. */
    INVALID_TOKEN,
    /** Refus définitif. */
    REJECTED
}
