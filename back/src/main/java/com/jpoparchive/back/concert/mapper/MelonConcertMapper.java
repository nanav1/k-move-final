package com.jpoparchive.back.concert.mapper;

import com.jpoparchive.back.concert.dto.collection.ConcertCollectionDto;
import com.jpoparchive.back.concert.dto.collection.ConcertSessionDto;
import com.jpoparchive.back.concert.dto.collection.SeatPriceDto;
import com.jpoparchive.back.concert.dto.collection.TicketScheduleDto;
import com.jpoparchive.back.external.melon.MelonConcertCatalogCrawler.Product;
import com.jpoparchive.back.external.melon.dto.MelonNoticeDetailDto;
import com.jpoparchive.back.external.melon.parser.MelonDateParser;
import org.jsoup.Jsoup;
import org.springframework.stereotype.Component;

import java.util.List;

@Component
public class MelonConcertMapper {

    private final MelonDateParser dateParser;

    public MelonConcertMapper(MelonDateParser dateParser) {
        this.dateParser = dateParser;
    }

    public ConcertCollectionDto toCollectionDto(MelonNoticeDetailDto detail) {
        return new ConcertCollectionDto(
                "MELON",
                detail.externalNoticeId(),
                detail.externalProductId(),
                detail.originalUrl(),
                detail.concertTitle(),
                detail.venue(),
                detail.imageUrl(),
                detail.artists(),
                detail.sessions().stream()
                        .map(session -> new ConcertSessionDto(
                                session.concertDate(), session.startTime()
                        ))
                        .toList(),
                detail.ticketSchedules().stream()
                        .map(schedule -> new TicketScheduleDto(
                                schedule.saleType(), schedule.startAt(), null, null, null
                        ))
                        .toList(),
                detail.seatPrices().stream()
                        .map(price -> new SeatPriceDto(price.seatType(), price.price()))
                        .toList()
        );
    }

    public ConcertCollectionDto toCollectionDto(Product product) {
        String timeText = Jsoup.parseBodyFragment(product.performanceTimeHtml())
                .body()
                .wholeText();

        List<ConcertSessionDto> sessions = dateParser.parseSessions(timeText).stream()
                .filter(session -> !session.concertDate().isBefore(product.startDate()))
                .filter(session -> !session.concertDate().isAfter(product.endDate()))
                .map(session -> new ConcertSessionDto(session.concertDate(), session.startTime()))
                .distinct()
                .toList();

        if (sessions.isEmpty()) {
            if (!product.startDate().equals(product.endDate())) {
                throw new IllegalArgumentException(
                        "멜론 상품의 공연 회차를 확인할 수 없습니다. prodId=" + product.productId()
                );
            }
            sessions = List.of(new ConcertSessionDto(product.startDate(), null));
        }

        return new ConcertCollectionDto(
                "MELON",
                null,
                product.productId(),
                product.productUrl(),
                product.title(),
                product.venueName(),
                product.imageUrl(),
                List.of(),
                sessions,
                List.of(),
                List.of()
        );
    }
}