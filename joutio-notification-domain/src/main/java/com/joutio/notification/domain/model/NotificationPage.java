package com.joutio.notification.domain.model;

import java.util.List;

/** Une page de l'inbox, la plus récente d'abord, au format des pages du BFF ; lue une fois à l'ouverture. */
public record NotificationPage(List<Notification> content, int page, int size, long totalElements, int totalPages,
                               boolean first, boolean last) {

    public static NotificationPage of(List<Notification> content, long totalElements, int number, int size) {
        int totalPages = size == 0 ? 0 : (int) ((totalElements + size - 1) / size);
        return new NotificationPage(List.copyOf(content), number, size, totalElements, totalPages, number == 0,
                number >= totalPages - 1);
    }
}
