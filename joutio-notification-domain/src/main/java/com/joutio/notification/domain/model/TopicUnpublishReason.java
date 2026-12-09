package com.joutio.notification.domain.model;

/** Pourquoi un sujet du destinataire est repassé en brouillon sans qu'il l'ait demandé. */
public enum TopicUnpublishReason {
    /** Moins de questions jouables que le minimum de publication. */
    NOT_ENOUGH_QUESTIONS,
    /** La suppression du compte d'un membre de l'équipe lui a retiré des questions. */
    ACCOUNT_DELETION
}
