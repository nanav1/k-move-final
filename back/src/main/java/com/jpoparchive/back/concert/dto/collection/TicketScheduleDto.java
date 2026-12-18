package com.jpoparchive.back.concert.dto.collection;

import java.time.LocalDateTime;

public record TicketScheduleDto(
        String saleType,
        LocalDateTime startAt,
        LocalDateTime endAt,
        String saleUrl,
        String conditions,
        String externalScheduleId
) {
    public TicketScheduleDto(
            String saleType, LocalDateTime startAt, LocalDateTime endAt,
            String saleUrl, String conditions
    ) {
        this(saleType, startAt, endAt, saleUrl, conditions, null);
    }
}