package com.jpoparchive.back.concert.dto.response;

public record TicketPriceResponse(
        Integer ticketScheduleId,
        String seatType,
        Integer price,
        String currency
) {
}