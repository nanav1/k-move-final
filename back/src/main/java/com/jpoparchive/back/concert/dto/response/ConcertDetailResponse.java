package com.jpoparchive.back.concert.dto.response;

import java.util.List;

public record ConcertDetailResponse(
        ConcertInfoResponse concert,
        List<ConcertSessionResponse> sessions,
        List<TicketPriceResponse> ticketPrices,
        List<TicketScheduleResponse> ticketSchedules,
        List<ConcertSourceResponse> sources
) {
}