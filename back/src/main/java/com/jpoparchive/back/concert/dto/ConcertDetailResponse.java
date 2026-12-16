package com.jpoparchive.back.concert.dto;

import java.util.List;

// DTO 종합
public record ConcertDetailResponse(
        ConcertResponse concert,
        List<ConcertSessionResponse> sessions,
        ConcertSetlistResponse setlist,
        List<?> ticketSchedules,
        List<?> ticketPrices,
        List<?> sources
) {}