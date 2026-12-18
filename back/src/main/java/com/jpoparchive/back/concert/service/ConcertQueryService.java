package com.jpoparchive.back.concert.service;

import com.jpoparchive.back.concert.dto.response.*;
import com.jpoparchive.back.concert.entity.*;
import com.jpoparchive.back.concert.repository.*;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.time.LocalDate;
import java.util.ArrayList;
import java.util.Comparator;
import java.util.List;

import java.time.LocalDateTime;
import java.time.OffsetDateTime;
import java.time.ZoneOffset;

import com.jpoparchive.back.concert.dto.ConcertResponse;

import java.time.ZoneId;
import java.util.LinkedHashMap;
import java.util.Map;

import com.jpoparchive.back.common.exception.BusinessException;
import com.jpoparchive.back.common.exception.ErrorCode;
import com.jpoparchive.back.concert.util.TicketTypeResolver;
import com.jpoparchive.back.concert.util.ConcertStatusResolver;

@Service
@RequiredArgsConstructor
@Transactional(readOnly = true)
public class ConcertQueryService {

    private final ConcertRepository concertRepository;
    private final ConcertArtistRepository artistRepository;
    private final ConcertSessionRepository sessionRepository;
    private final ConcertSourceRepository sourceRepository;
    private final TicketSaleRepository ticketSaleRepository;

    // 공연 및 예매 일정 조회
    public ConcertListResponse getConcertList(
            LocalDate startDate,
            LocalDate endDate
    ) {
        List<ConcertEventResponse> events = new ArrayList<>();

        List<ConcertSession> sessions =
                sessionRepository
                        .findByConcertDateGreaterThanEqualAndConcertDateLessThan(
                                startDate, endDate
                        );

        for (ConcertSession session : sessions) {
            events.add(toConcertEvent(session));
        }

        List<TicketSale> ticketSales =
                ticketSaleRepository
                        .findByStartAtGreaterThanEqualAndStartAtLessThan(
                                startDate.atStartOfDay(),
                                endDate.atStartOfDay()
                        );

        for (TicketSale ticketSale : ticketSales) {
            events.add(toTicketEvent(ticketSale));
        }

        events.sort(
                Comparator.comparing(ConcertEventResponse::date)
                        .thenComparing(
                                ConcertEventResponse::startTime,
                                Comparator.nullsLast(
                                        Comparator.naturalOrder()
                                )
                        )
                        .thenComparing(ConcertEventResponse::eventId)
        );

        return new ConcertListResponse(events);
    }

    // 공연 회차를 캘린더 DTO로 변환
    private ConcertEventResponse toConcertEvent(
            ConcertSession session
    ) {
        Concert concert = session.getConcert();

        return new ConcertEventResponse(
                "session:" + session.getSessionId(),
                "CONCERT",
                concert.getConcertId(),
                session.getSessionId(),
                null,
                concert.getName(),
                getArtists(concert.getConcertId()),
                session.getConcertDate(),
                session.getStartTime(),
                session.getVenueName(),
                concert.getImageUrl(),
                null,
                ConcertStatusResolver.resolveConcert(
                        session.getStatus(),
                        session.getConcertDate(),
                        session.getConcertDate()
                ),
                false,
                false
        );
    }

    // 예매 일정을 캘린더 DTO로 변환
    private ConcertEventResponse toTicketEvent(
            TicketSale ticketSale
    ) {
        Concert concert = ticketSale.getConcert();

        return new ConcertEventResponse(
                "ticket:" + ticketSale.getTicketSaleId(),
                "TICKET",
                concert.getConcertId(),
                null,
                ticketSale.getTicketSaleId(),
                concert.getName(),
                getArtists(concert.getConcertId()),
                ticketSale.getStartAt().toLocalDate(),
                ticketSale.getStartAt().toLocalTime(),
                concert.getVenueName(),
                concert.getImageUrl(),
                TicketTypeResolver.resolve(ticketSale.getSaleType()),
                ConcertStatusResolver.resolveTicket(
                        ticketSale.getStatus(),
                        ticketSale.getStartAt(),
                        ticketSale.getEndAt()
                ),
                false,
                false
        );
    }

    // 출연 아티스트 조회 및 DTO 변환
    private List<ConcertArtistResponse> getArtists(
            Integer concertId
    ) {
        return artistRepository
                .findByConcert_ConcertId(concertId)
                .stream()
                .map(artist -> new ConcertArtistResponse(
                        artist.getArtistId(),
                        artist.getArtistName()
                ))
                .toList();
    }

    // 공연 상세 조회
    public ConcertDetailResponse getConcertDetail(
            Integer concertId
    ) {

        Concert concert =
                concertRepository.findById(concertId)
                        .orElseThrow(() ->
                                new BusinessException(
                                        ErrorCode.NOT_FOUND
                                )
                        );


        // 참여 아티스트 조회
        List<ConcertArtistResponse> artists =
                getArtists(concertId);


        // 공연 정보 출처 조회
        List<ConcertSource> sourceEntities =
                sourceRepository
                        .findByConcert_ConcertId(concertId);

        List<ConcertSourceResponse> sources =
                sourceEntities.stream()
                        .map(source -> new ConcertSourceResponse(
                                source.getSourceName(),
                                source.getOriginalUrl()
                        ))
                        .toList();


        ConcertSourceResponse primarySource =
                sources.isEmpty()
                        ? null
                        : sources.get(0);


        // 외부 세트리스트 식별자 조회
        String setlistId = sourceEntities.stream()
                .filter(source ->
                        "setlist.fm".equalsIgnoreCase(
                                source.getSourceName()
                        )
                )
                .map(ConcertSource::getExternalNoticeId)
                .filter(java.util.Objects::nonNull)
                .findFirst()
                .orElse(null);


        // 공연 회차 조회
        List<ConcertSessionResponse> sessions =
                getSessions(concertId);


        // 대표 회차 정보 조회
        ConcertSession firstSession =
                sessions.isEmpty()
                        ? null
                        : sessionRepository
                        .findById(
                                sessions.get(0).sessionId()
                        )
                        .orElse(null);


        // 공연 기본 정보
        ConcertInfoResponse concertInfo =
                new ConcertInfoResponse(

                        concert.getConcertId(),
                        "db:" + concert.getConcertId(),
                        concert.getName(),

                        artists,

                        concert.getVenueName(),
                        concert.getImageUrl(),

                        ConcertStatusResolver.resolveConcert(
                                concert.getStatus(),
                                concert.getPeriodStart(),
                                concert.getPeriodEnd()
                        ),

                        primarySource == null
                                ? null
                                : primarySource.source(),

                        primarySource == null
                                ? null
                                : primarySource.sourceUrl(),

                        concert.getPeriodStart(),
                        concert.getPeriodEnd(),

                        setlistId,

                        firstSession == null
                                ? concert.getRegion()
                                : firstSession.getRegion(),

                        firstSession == null
                                ? null
                                : firstSession.getCountry(),

                        null
                );


        // 예매 정보 조회
        List<TicketSale> ticketSales =
                ticketSaleRepository
                        .findByConcert_ConcertId(concertId);


        List<TicketScheduleResponse> ticketSchedules =
                getTicketSchedules(ticketSales, sourceEntities);

        List<TicketPriceResponse> ticketPrices =
                getTicketPrices(ticketSales);


        // 공연 상세 응답
        return new ConcertDetailResponse(

                concertInfo,
                sessions,
                ticketPrices,
                ticketSchedules,
                sources,

                // DB 공연의 셋리스트는 회차별 API로 조회
                null
        );
    }

    // 공연 회차 조회
    private List<ConcertSessionResponse> getSessions(
            Integer concertId
    ) {
        List<ConcertSession> sessions = sessionRepository
                .findByConcert_ConcertId(concertId)
                .stream()
                .sorted(
                        Comparator.comparing(ConcertSession::getConcertDate)
                                .thenComparing(
                                        ConcertSession::getStartTime,
                                        Comparator.nullsLast(
                                                Comparator.naturalOrder()
                                        )
                                )
                                .thenComparing(ConcertSession::getSessionId)
                )
                .toList();

        List<ConcertSessionResponse> responses = new ArrayList<>();

        for (int i = 0; i < sessions.size(); i++) {

            ConcertSession session = sessions.get(i);

            responses.add(new ConcertSessionResponse(
                    session.getSessionId(),
                    "db:" + session.getSessionId(),
                    i + 1,
                    true,
                    session.getConcertDate(),
                    session.getStartTime(),
                    ConcertStatusResolver.resolveConcert(
                            session.getStatus(),
                            session.getConcertDate(),
                            session.getConcertDate()
                    ),
                    false
            ));
        }

        return responses;
    }

    // 예매 일정 조회
    private List<TicketScheduleResponse> getTicketSchedules(
            List<TicketSale> ticketSales,
            List<ConcertSource> sources
    ) {
        return ticketSales.stream()
                .map(ticket -> new TicketScheduleResponse(
                        ticket.getTicketSaleId(),
                        ticket.getSession() == null
                                ? null
                                : ticket.getSession().getSessionId(),
                        TicketTypeResolver.resolve(ticket.getSaleType()),
                        toOffsetDateTime(ticket.getStartAt()),
                        toOffsetDateTime(ticket.getEndAt()),
                        ConcertStatusResolver.resolveTicket(
                                ticket.getStatus(),
                                ticket.getStartAt(),
                                ticket.getEndAt()
                        ),
                        ticket.getVendor(),
                        resolveTicketUrl(ticket, sources),
                        ticket.getConditions()
                ))
                .toList();
    }

    private String resolveTicketUrl(
            TicketSale ticket,
            List<ConcertSource> sources
    ) {
        // 실제 예매 URL이 있으면 우선 사용
        if (ticket.getSaleUrl() != null
                && !ticket.getSaleUrl().isBlank()) {
            return ticket.getSaleUrl();
        }

        // 예매 URL이 없으면 동일 예매처의 원본 URL 사용
        return sources.stream()
                .filter(source ->
                        source.getSourceName().equals(ticket.getVendor())
                )
                .map(ConcertSource::getOriginalUrl)
                .filter(url -> url != null && !url.isBlank())
                .findFirst()
                .orElse(null);
    }

    // 예매 가격 조회
    private List<TicketPriceResponse> getTicketPrices(
            List<TicketSale> ticketSales
    ) {
        List<TicketPriceResponse> prices = new ArrayList<>();

        for (TicketSale ticket : ticketSales) {

            if (ticket.getPrices() == null) {
                continue;
            }

            for (var price : ticket.getPrices()) {
                prices.add(new TicketPriceResponse(
                        ticket.getTicketSaleId(),
                        price.seatType(),
                        price.price(),
                        "KRW"
                ));
            }
        }

        return prices;
    }

    // 국내 예매 일정에 시간대 정보 추가
    private OffsetDateTime toOffsetDateTime(LocalDateTime dateTime) {

        if (dateTime == null) {
            return null;
        }

        return dateTime.atOffset(ZoneOffset.ofHours(9));
    }

    // 아티스트별 예정 공연 조회
    public com.jpoparchive.back.concert.dto.ConcertListResponse
    getUpcomingArtistConcerts(

            String artistId,
            int page,
            int limit,
            String countryCode

    ) {

        LocalDate today =
                LocalDate.now(
                        ZoneId.of("Asia/Seoul")
                );


        // 예정 공연 회차 조회
        List<ConcertSession> sessions =
                sessionRepository.findUpcomingByArtistId(
                        artistId,
                        today,
                        countryCode
                );


        // 동일 공연의 여러 회차를 하나의 공연으로 통합
        Map<Integer, ConcertSession> uniqueConcerts =
                new LinkedHashMap<>();

        for (ConcertSession session : sessions) {

            uniqueConcerts.putIfAbsent(
                    session.getConcert().getConcertId(),
                    session
            );
        }


        // 페이지 계산
        int total = uniqueConcerts.size();

        long offset = (long) (page - 1) * limit;


        // 공연 목록 DTO 변환
        List<ConcertResponse> items =
                uniqueConcerts.values()
                        .stream()
                        .skip(offset)
                        .limit(limit)
                        .map(session ->
                                toUpcomingConcert(
                                        session,
                                        artistId
                                )
                        )
                        .toList();


        return new
                com.jpoparchive.back.concert.dto.ConcertListResponse(

                items,
                page,
                total,
                offset + items.size() < total
        );
    }

    // 예정 공연을 아티스트별 공연 목록 DTO로 변환
    private ConcertResponse toUpcomingConcert(

            ConcertSession session,
            String artistId

    ) {

        Concert concert = session.getConcert();


        // 참여 아티스트 조회
        List<ConcertArtistResponse> artists =
                getArtists(concert.getConcertId());


        ConcertArtistResponse mainArtist =
                artists.stream()
                        .filter(artist ->
                                artistId.equals(
                                        artist.artistId()
                                )
                        )
                        .findFirst()
                        .orElse(null);


        // 아티스트 목록 DTO 변환
        List<ConcertResponse.ArtistSummary> artistSummaries =
                artists.stream()
                        .map(artist ->
                                new ConcertResponse.ArtistSummary(
                                        artist.artistId(),
                                        artist.name()
                                )
                        )
                        .toList();


        return new ConcertResponse(

                concert.getConcertId().longValue(),

                null,

                concert.getName(),

                artistId,

                mainArtist == null
                        ? null
                        : mainArtist.name(),

                session.getConcertDate(),

                session.getVenueName(),

                session.getRegion(),

                session.getCountry(),

                null,

                concert.getImageUrl(),

                null,

                null,

                ConcertStatusResolver.resolveConcert(
                        session.getStatus(),
                        session.getConcertDate(),
                        session.getConcertDate()
                ),

                artistSummaries
        );
    }
}