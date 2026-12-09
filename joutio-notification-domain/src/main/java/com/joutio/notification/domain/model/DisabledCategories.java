package com.joutio.notification.domain.model;

import org.jmolecules.ddd.types.ValueObject;
import java.util.Collections;
import java.util.EnumSet;
import java.util.Set;

/** Les catégories qu'un joueur a coupées ; toutes les autres sont actives. */
public record DisabledCategories(Set<NotificationCategory> categories) implements ValueObject {

    public DisabledCategories {
        Set<NotificationCategory> ordered = EnumSet.noneOf(NotificationCategory.class);
        ordered.addAll(categories);
        categories = Collections.unmodifiableSet(ordered);
    }

    public static DisabledCategories none() {
        return new DisabledCategories(Set.of());
    }

    public boolean contains(NotificationCategory category) {
        return categories.contains(category);
    }

    public DisabledCategories with(NotificationCategory category) {
        Set<NotificationCategory> updated = EnumSet.noneOf(NotificationCategory.class);
        updated.addAll(categories);
        updated.add(category);
        return new DisabledCategories(updated);
    }

    public DisabledCategories without(NotificationCategory category) {
        Set<NotificationCategory> updated = EnumSet.noneOf(NotificationCategory.class);
        updated.addAll(categories);
        updated.remove(category);
        return new DisabledCategories(updated);
    }
}
