package com.joutio.notification.domain.model;

import com.joutio.notification.domain.identifier.GameIdentifier;
import org.junit.jupiter.api.Test;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;

class NotificationTypeTest {

    @Test
    void challengeFromAGame_isARematch() {
        assertEquals(NotificationCategory.REMATCH, NotificationType.CHALLENGE_RECEIVED.category(new GameIdentifier("game-1")));
        assertEquals(NotificationCategory.ROOM, NotificationType.CHALLENGE_RECEIVED.category(null));
    }

    @Test
    void unpublishedTopic_isMandatory_andInTheQuestionCategory() {
        assertTrue(NotificationType.TOPIC_UNPUBLISHED.mandatory());
        assertEquals(NotificationCategory.QUESTION, NotificationType.TOPIC_UNPUBLISHED.category(null));
        assertFalse(NotificationType.FOLLOW.mandatory());
    }

    @Test
    void onlyAReportIsAnonymous() {
        assertTrue(NotificationType.QUESTION_REPORTED.anonymous());
        assertFalse(NotificationType.FOLLOW.anonymous());
    }
}
