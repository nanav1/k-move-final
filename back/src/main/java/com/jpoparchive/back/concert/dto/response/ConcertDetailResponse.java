package com.jpoparchive.back.concert.dto.response;

import com.jpoparchive.back.concert.dto.ConcertSetlistResponse;

import java.util.List;

// 공연 상세 공통 응답
public record ConcertDetailResponse(

        ConcertInfoResponse concert,

        List<ConcertSessionResponse> sessions,

        List<TicketPriceResponse> ticketPrices,

        List<TicketScheduleResponse> ticketSchedules,

        List<ConcertSourceResponse> sources,

        ConcertSetlistResponse setlist

) {}