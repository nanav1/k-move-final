package com.jpoparchive.back.concert.mapper;

import com.jpoparchive.back.concert.dto.collection.*;
import com.jpoparchive.back.external.melon.dto.MelonNoticeDetailDto;
import org.springframework.stereotype.Component;

@Component
public class MelonConcertMapper {

    public ConcertCollectionDto toCollectionDto(
            MelonNoticeDetailDto detail
    ) {

        return new ConcertCollectionDto(
                "MELON",
                detail.externalNoticeId(),
                null,
                detail.originalUrl(),
                detail.concertTitle(),
                detail.venue(),
                detail.imageUrl(),
                detail.artists(),

                detail.sessions().stream()
                        .map(session -> new ConcertSessionDto(
                                session.concertDate(),
                                session.startTime()
                        ))
                        .toList(),

                detail.ticketSchedules().stream()
                        .map(schedule -> new TicketScheduleDto(
                                schedule.saleType(),
                                schedule.startAt(),
                                null,
                                null,
                                null
                        ))
                        .toList(),

                detail.seatPrices().stream()
                        .map(price -> new SeatPriceDto(
                                price.seatType(),
                                price.price()
                        ))
                        .toList()
        );
    }
}