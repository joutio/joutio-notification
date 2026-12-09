package com.joutio.notification.domain.model;

/** Catégorie de préférence d'une notification (un interrupteur dans les réglages). */
public enum NotificationCategory {
    FOLLOW,
    ROOM,
    /** Revanches : défi nominatif lancé depuis le résultat d'une partie. */
    REMATCH,
    /** Les sujets du joueur : signalements de questions, dépublication. */
    QUESTION,
    /** Informations obligatoires sur le compte (suspension) : ne se coupe pas. */
    ACCOUNT;

    /** Le joueur peut couper la catégorie. */
    public boolean optional() {
        return this != ACCOUNT;
    }
}
