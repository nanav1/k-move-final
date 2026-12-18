package com.jpoparchive.back.external.yes24.dto;

import java.time.LocalDateTime;

public record Yes24NoticeDto(

        String externalNoticeId,
        String noticeTitle,
        LocalDateTime ticketOpenDate,
        String originalUrl,
        String imageUrl

) {
}