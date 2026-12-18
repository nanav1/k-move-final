package com.jpoparchive.back.concert.dto.response;

import java.time.LocalDate;
import java.time.LocalTime;

public record HomeConcertResponse(
        Integer concertId,
        String title,
        String artistName,
        String imageUrl,
        LocalDate concertDate,
        LocalTime startTime,
        String venue,
        String status,
        boolean isFavorite
) {
}