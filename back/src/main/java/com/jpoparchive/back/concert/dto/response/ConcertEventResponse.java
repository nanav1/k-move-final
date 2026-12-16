package com.jpoparchive.back.concert.dto.response;

import java.time.LocalDate;
import java.time.LocalTime;
import java.util.List;

public record ConcertEventResponse(
        String eventId,
        String eventType,
        Integer concertId,
        Integer sessionId,
        Integer ticketScheduleId,
        String title,
        List<ConcertArtistResponse> artists,
        LocalDate date,
        LocalTime startTime,
        String venue,
        String imageUrl,
        String ticketType,
        String status,
        boolean isFavorite,
        boolean hasReview
) {
}