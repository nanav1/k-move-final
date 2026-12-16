package com.jpoparchive.back.external.melon.dto;

import java.time.LocalDateTime;

public record MelonTicketScheduleDto(
        String saleType,
        LocalDateTime startAt
) {
}