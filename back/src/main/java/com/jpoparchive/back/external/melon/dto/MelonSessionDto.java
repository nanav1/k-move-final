package com.jpoparchive.back.external.melon.dto;

import java.time.LocalDate;
import java.time.LocalTime;

public record MelonSessionDto(
        LocalDate concertDate,
        LocalTime startTime
) {
}
