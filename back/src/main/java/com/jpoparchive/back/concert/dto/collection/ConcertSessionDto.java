package com.jpoparchive.back.concert.dto.collection;

import java.time.LocalDate;
import java.time.LocalTime;

public record ConcertSessionDto(
        LocalDate concertDate,
        LocalTime startTime
) {
}