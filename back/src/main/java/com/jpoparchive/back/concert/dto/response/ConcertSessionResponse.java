package com.jpoparchive.back.concert.dto.response;

import java.time.LocalDate;
import java.time.LocalTime;

public record ConcertSessionResponse(
        Integer sessionId,
        String sessionKey,
        Integer sessionNumber,
        boolean confirmed,
        LocalDate concertDate,
        LocalTime startTime,
        String status,
        boolean hasReview
) {
}