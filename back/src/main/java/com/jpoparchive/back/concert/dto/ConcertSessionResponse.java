package com.jpoparchive.back.concert.dto;

import java.time.LocalDate;
import java.time.LocalTime;

// 공연 회차
public record ConcertSessionResponse(
        Long sessionId,
        String sessionKey,
        int sessionNumber,
        boolean confirmed,
        LocalDate concertDate,
        LocalTime startTime,
        String status
) {}