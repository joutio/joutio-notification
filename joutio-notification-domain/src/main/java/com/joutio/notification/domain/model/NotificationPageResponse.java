package com.joutio.notification.domain.model;

import java.util.List;

/** Une page de l'inbox, la plus récente d'abord, au format des pages du BFF. */
public record NotificationPageResponse(List<NotificationResponse> content, int page, int size, long totalElements,
                                       int totalPages, boolean first, boolean last) {

    public static NotificationPageResponse of(NotificationPage page, int number, int size) {
        int totalPages = size == 0 ? 0 : (int) ((page.totalElements() + size - 1) / size);
        return new NotificationPageResponse(page.content().stream().map(NotificationResponse::of).toList(), number,
                size, page.totalElements(), totalPages, number == 0, number >= totalPages - 1);
    }
}
