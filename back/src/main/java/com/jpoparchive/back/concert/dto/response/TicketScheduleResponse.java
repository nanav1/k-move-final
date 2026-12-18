package com.jpoparchive.back.concert.dto.response;

import java.time.OffsetDateTime;

public record TicketScheduleResponse(
        Integer ticketScheduleId,
        Integer sessionId,
        String ticketType,
        OffsetDateTime startAt,
        OffsetDateTime endAt,
        String status,
        String provider,
        String ticketUrl,
        String conditions
) {
}