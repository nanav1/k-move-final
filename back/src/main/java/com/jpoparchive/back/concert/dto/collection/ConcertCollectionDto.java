package com.jpoparchive.back.concert.dto.collection;

import java.util.List;

public record ConcertCollectionDto(
        String sourceName,
        String externalNoticeId,
        String externalProductId,
        String originalUrl,
        String title,
        String venueName,
        String imageUrl,
        List<String> artists,
        List<ConcertSessionDto> sessions,
        List<TicketScheduleDto> ticketSchedules,
        List<SeatPriceDto> seatPrices
) {
}