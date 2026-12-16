package com.jpoparchive.back.external.melon.dto;

public record MelonNoticeDto (
        String externalNoticeId,
        String noticeTitle,
        String ticketOpenDateRaw,
        String originalUrl,
        String imageUrl,
        String registeredDate
) {
}
