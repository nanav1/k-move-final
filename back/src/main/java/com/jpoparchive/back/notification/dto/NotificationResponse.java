package com.jpoparchive.back.notification.dto;

import java.time.LocalDateTime;
import java.util.List;

public record NotificationResponse(

        Integer notificationId,

        String notificationType,

        String content,

        String targetTitle,

        Integer concertId,

        Integer ticketSaleId,

        Integer reviewId,

        boolean isRead,

        boolean targetAvailable,

        LocalDateTime createdAt

) {

    public record ListResponse(

            List<NotificationResponse> items,

            long unreadCount,

            boolean hasMore

    ) {}
}