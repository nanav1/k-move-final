package com.jpoparchive.back.external.ticketlink.dto;

import com.jpoparchive.back.concert.dto.collection.ConcertSessionDto;
import com.jpoparchive.back.concert.dto.collection.TicketScheduleDto;
import com.jpoparchive.back.concert.dto.collection.SeatPriceDto;

import java.util.List;

public record TicketlinkNoticeDetailDto(
        String externalNoticeId,
        String externalProductId,
        String concertTitle,
        String originalUrl,
        String imageUrl,
        String venue,
        String ageLimit,
        String runningTime,
        List<String> artists,
        List<ConcertSessionDto> sessions,
        List<TicketScheduleDto> ticketSchedules,
        List<SeatPriceDto> seatPrices
) {
}