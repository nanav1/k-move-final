package com.jpoparchive.back.concert.dto.response;

import java.time.OffsetDateTime;

public record HomeTicketResponse(
        Integer ticketId,
        Integer concertId,
        String title,
        String artistName,
        String artistImageUrl,
        String type,
        OffsetDateTime startDate,
        OffsetDateTime endDate,
        String status,
        boolean isFavorite
) {
}