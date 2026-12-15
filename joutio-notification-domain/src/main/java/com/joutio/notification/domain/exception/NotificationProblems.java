package com.joutio.notification.domain.exception;

import com.joutio.microservice.core.domain.exception.BaseProblem;
import com.joutio.microservice.core.domain.exception.ProblemCategory;
import java.util.Map;

/** Les problèmes de notification : ceux d'une notification portent son id, ceux d'une valeur non. */
public final class NotificationProblems {

    private NotificationProblems() {
    }

    public static class NotNotificationRecipientProblem extends NotificationProblem {
        public NotNotificationRecipientProblem(String notificationId, String requestedBy) {
            super(
                    "urn:joutio:notification:notRecipient",
                    ProblemCategory.PERMISSION,
                    "Notification of another player",
                    "Only the recipient can change this notification",
                    Map.of("notificationId", notificationId, "requestedBy", requestedBy));
        }
    }

    public static class AnonymousNotificationActorProblem extends NotificationProblem {
        public AnonymousNotificationActorProblem(String notificationId) {
            super(
                    "urn:joutio:notification:anonymousActor",
                    ProblemCategory.BUSINESS_INVALID_COMMAND,
                    "Anonymous notification",
                    "This notification type never keeps its actor",
                    Map.of("notificationId", notificationId));
        }
    }

    public static class MandatoryCategoryProblem extends BaseProblem {
        public MandatoryCategoryProblem(String category) {
            super(
                    "urn:joutio:notification:mandatoryCategory",
                    ProblemCategory.BUSINESS_INVALID_COMMAND,
                    "Mandatory notification category",
                    "This notification category cannot be disabled",
                    Map.of("category", category));
        }
    }

    public static class InvalidPushTokenProblem extends BaseProblem {
        public InvalidPushTokenProblem() {
            super(
                    "urn:joutio:notification:invalidPushToken",
                    ProblemCategory.VALIDATION,
                    "Invalid push token",
                    "A push token is an Expo push token of at most 255 characters",
                    Map.of());
        }
    }

    public static class ActorPseudonymEmptyProblem extends BaseProblem {
        public ActorPseudonymEmptyProblem() {
            super(
                    "urn:joutio:notification:actorPseudonymEmpty",
                    ProblemCategory.VALIDATION,
                    "Actor pseudonym cannot be empty",
                    "A copied pseudonym is never empty",
                    Map.of());
        }
    }
}
