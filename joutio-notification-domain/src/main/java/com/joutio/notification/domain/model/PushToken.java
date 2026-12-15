package com.joutio.notification.domain.model;

import com.joutio.notification.domain.exception.NotificationProblems;
import org.jmolecules.ddd.types.ValueObject;

import java.util.regex.Pattern;

/** Le jeton Expo d'un appareil ({@code ExponentPushToken[…]}), au plus {@value #MAX_LENGTH} caractères. */
public record PushToken(String value) implements ValueObject {

    public static final int MAX_LENGTH = 255;
    private static final Pattern FORMAT = Pattern.compile("(?:ExponentPushToken|ExpoPushToken)\\[[A-Za-z0-9_-]+]");

    public PushToken {
        if (value == null || value.length() > MAX_LENGTH || !FORMAT.matcher(value).matches()) {
            throw new NotificationProblems.InvalidPushTokenProblem();
        }
    }
}
