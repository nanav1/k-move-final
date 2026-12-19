package com.jpoparchive.back.concert.dto.collection;

import java.time.LocalDate;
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
        List<SeatPriceDto> seatPrices,
        LocalDate periodStart,
        LocalDate periodEnd
) {
    public ConcertCollectionDto(
            String sourceName, String externalNoticeId, String externalProductId, String originalUrl,
            String title, String venueName, String imageUrl, List<String> artists,
            List<ConcertSessionDto> sessions, List<TicketScheduleDto> ticketSchedules, List<SeatPriceDto> seatPrices
    ) {
        this(sourceName, externalNoticeId, externalProductId, originalUrl, title, venueName, imageUrl,
                artists, sessions, ticketSchedules, seatPrices, null, null);
    }
}