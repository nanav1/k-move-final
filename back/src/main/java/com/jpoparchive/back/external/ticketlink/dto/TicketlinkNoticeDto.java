package com.jpoparchive.back.external.ticketlink.dto;

import com.fasterxml.jackson.annotation.JsonIgnoreProperties;

@JsonIgnoreProperties(ignoreUnknown = true)
public record TicketlinkNoticeDto(
        Integer noticeId,
        Integer productId,
        String title,
        String content,
        String ticketOpenDatetime,
        String placeName,
        String imagePath,
        String reserveWebUrl
) {
}