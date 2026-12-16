package com.jpoparchive.back.concert.dto.response;

import java.time.LocalDate;
import java.util.List;

public record ConcertInfoResponse(
        Integer concertId,
        String concertKey,
        String title,
        List<ConcertArtistResponse> artists,
        String venue,
        String imageUrl,
        String status,
        String source,
        String sourceUrl,
        LocalDate startDate,
        LocalDate endDate
) {
}