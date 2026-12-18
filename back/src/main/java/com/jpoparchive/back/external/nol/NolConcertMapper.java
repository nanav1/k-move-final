package com.jpoparchive.back.external.nol;

import com.jpoparchive.back.concert.dto.collection.ConcertCollectionDto;
import com.jpoparchive.back.concert.dto.collection.TicketScheduleDto;
import com.jpoparchive.back.external.nol.dto.NolNoticeDto;
import com.jpoparchive.back.external.nol.dto.NolTicketDateDto;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Component;

import java.time.LocalDateTime;
import java.time.format.DateTimeParseException;
import java.util.ArrayList;
import java.util.List;

@Component
@RequiredArgsConstructor
public class NolConcertMapper {

    private final NolDetailParser detailParser;
    private final NolDateParser dateParser;
    private final NolPriceParser priceParser;
    private final NolArtistParser artistParser;

    private static final String SOURCE_NAME = "NOL";

    private static final String NOTICE_LIST_URL =
            "https://nol.yanolja.com/ticket/display/upcoming";

    private static final String PRODUCT_URL =
            "https://tickets.interpark.com/goods/";

    public ConcertCollectionDto toCollectionDto(
            NolNoticeDto notice
    ) {

        String dateInfo =
                detailParser.extractDateInfo(notice.goodsInfo());

        String priceInfo =
                detailParser.extractPriceInfo(notice.goodsInfo());

        String originalUrl =
                notice.goodsCode() == null
                        || notice.goodsCode().isBlank()
                        ? NOTICE_LIST_URL
                        : PRODUCT_URL + notice.goodsCode();

        return new ConcertCollectionDto(
                SOURCE_NAME,
                String.valueOf(notice.id()),
                notice.goodsCode(),
                resolveOriginalUrl(notice),
                notice.title(),
                notice.venueName(),
                notice.goodsPosterImageUrl(),

                artistParser.parseArtists(
                        notice.castingInfo()
                ),

                dateParser.parseSessions(
                        dateInfo,
                        notice.goodsStartDate(),
                        notice.goodsEndDate()
                ),

                parseTicketSchedules(notice),

                priceParser.parseSeatPrices(priceInfo)
        );
    }

    private String resolveOriginalUrl(NolNoticeDto notice) {

        String goodsCode = notice.goodsCode();

        if (goodsCode == null || goodsCode.isBlank()) {
            return NOTICE_LIST_URL;
        }

        return PRODUCT_URL + goodsCode;
    }

    private List<TicketScheduleDto> parseTicketSchedules(
            NolNoticeDto notice
    ) {

        if (notice.ticketDates() == null) {
            return List.of();
        }

        List<TicketScheduleDto> schedules =
                new ArrayList<>();

        for (NolTicketDateDto ticketDate : notice.ticketDates()) {

            if (ticketDate.ticketOpenDate() == null
                    || ticketDate.ticketOpenDate().isBlank()) {
                continue;
            }

            try {

                LocalDateTime startAt =
                        LocalDateTime.parse(
                                ticketDate.ticketOpenDate()
                        );

                schedules.add(
                        new TicketScheduleDto(
                                resolveSaleType(ticketDate),
                                startAt,
                                null,
                                null,
                                ticketDate.ticketOtherOpenName(),
                                ticketDate.ticketDateId() == null ? null : "date:" + ticketDate.ticketDateId()
                        )
                );

            } catch (DateTimeParseException e) {
                continue;
            }
        }

        return schedules.stream()
                .distinct()
                .toList();
    }

    private String resolveSaleType(
            NolTicketDateDto ticketDate
    ) {

        if (Integer.valueOf(1).equals(
                ticketDate.ticketOpenType()
        )) {
            return "GENERAL";
        }

        String name = ticketDate.ticketOtherOpenName();

        if (name != null
                && (name.contains("선예매")
                || name.contains("선구매"))) {

            return "PRESALE";
        }

        return "OTHER";
    }
}