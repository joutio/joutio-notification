package com.joutio.notification.domain.model;

import com.joutio.notification.domain.identifier.GameIdentifier;
import org.jspecify.annotations.Nullable;

/** Type d'une notification ; sa catégorie de préférence en découle. */
public enum NotificationType {
    /** Un joueur suit le destinataire. */
    FOLLOW,
    /** Défi reçu : invitation à répondre (source = le défi). */
    CHALLENGE_RECEIVED,
    /** Défi nominatif refusé par l'adversaire (source = le défi). */
    CHALLENGE_DECLINED,
    /** Défi accepté (source = la salle qu'il ouvre) : lien vers l'arène une fois la partie créée. */
    CHALLENGE_ACCEPTED,
    /** Relance (« wizz ») : un joueur présent appelle son adversaire absent ; une seule entrée par salle. */
    WIZZ,
    /** Signalement d'une question d'un sujet du destinataire, anonyme. */
    QUESTION_REPORTED,
    /** Un sujet du destinataire est repassé en brouillon sans qu'il l'ait demandé (motif porté). */
    TOPIC_UNPUBLISHED,
    /** Le compte du destinataire est suspendu. */
    ACCOUNT_SUSPENDED;

    /** Catégorie de préférence ; {@code gameId} distingue une revanche (défi lancé depuis une partie) d'un défi. */
    public NotificationCategory category(@Nullable GameIdentifier gameId) {
        return switch (this) {
            case FOLLOW -> NotificationCategory.FOLLOW;
            case CHALLENGE_RECEIVED -> challengeCategory(gameId);
            case CHALLENGE_DECLINED, CHALLENGE_ACCEPTED, WIZZ -> NotificationCategory.ROOM;
            case QUESTION_REPORTED, TOPIC_UNPUBLISHED -> NotificationCategory.QUESTION;
            case ACCOUNT_SUSPENDED -> NotificationCategory.ACCOUNT;
        };
    }

    /** Une notification obligatoire ignore les préférences : suspension du compte, sujet dépublié. */
    public boolean mandatory() {
        return this == ACCOUNT_SUSPENDED || this == TOPIC_UNPUBLISHED;
    }

    /** Une notification anonyme ne garde jamais son acteur : le signalant n'est pas révélé. */
    public boolean anonymous() {
        return this == QUESTION_REPORTED;
    }

    private static NotificationCategory challengeCategory(@Nullable GameIdentifier gameId) {
        if (gameId == null) {
            return NotificationCategory.ROOM;
        }
        return NotificationCategory.REMATCH;
    }
}
