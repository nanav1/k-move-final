package com.jpoparchive.back.concert.mapper;

import com.jpoparchive.back.concert.dto.collection.ConcertCollectionDto;
import com.jpoparchive.back.external.ticketlink.dto.TicketlinkNoticeDetailDto;
import org.springframework.stereotype.Component;

@Component
public class TicketlinkConcertMapper {

    public ConcertCollectionDto toCollectionDto(
            TicketlinkNoticeDetailDto detail) {

        return new ConcertCollectionDto(
                "TICKETLINK",
                detail.externalNoticeId(),
                detail.externalProductId(),
                detail.originalUrl(),
                detail.concertTitle(),
                detail.venue(),
                detail.imageUrl(),
                detail.artists(),
                detail.sessions(),
                detail.ticketSchedules(),
                detail.seatPrices()
        );
    }
}