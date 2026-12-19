package com.jpoparchive.back.external.melon.dto;

import java.time.LocalDateTime;
import java.util.List;

public record MelonNoticeDetailDto (
        String externalNoticeId,
        String externalProductId,
        String concertTitle,
        String originalUrl,
        String imageUrl,
        String venue,
        String ageLimit,
        String runningTime,
        List<MelonTicketScheduleDto> ticketSchedules,
        List<String> artists,
        List<MelonSessionDto> sessions,
        List<MelonSeatPriceDto> seatPrices
){
}
