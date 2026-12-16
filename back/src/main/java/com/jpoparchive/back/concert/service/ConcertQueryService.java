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
    public ConcertDetailResponse getConcertDetail(Integer concertId) {

        Concert concert = concertRepository.findById(concertId)
                .orElseThrow(() ->
                        new BusinessException(ErrorCode.NOT_FOUND)
                );

        List<ConcertArtistResponse> artists = getArtists(concertId);

        List<ConcertSourceResponse> sources = sourceRepository
                .findByConcert_ConcertId(concertId)
                .stream()
                .map(source -> new ConcertSourceResponse(
                        source.getSourceName(),
                        source.getOriginalUrl()
                ))
                .toList();

        ConcertSourceResponse primarySource =
                sources.isEmpty() ? null : sources.get(0);

        ConcertInfoResponse concertInfo = new ConcertInfoResponse(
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
                primarySource == null ? null : primarySource.source(),
                primarySource == null ? null : primarySource.sourceUrl(),
                concert.getPeriodStart(),
                concert.getPeriodEnd()
        );

        List<ConcertSessionResponse> sessions =
                getSessions(concertId);

        List<TicketSale> ticketSales =
                ticketSaleRepository.findByConcert_ConcertId(concertId);

        List<TicketScheduleResponse> ticketSchedules =
                getTicketSchedules(ticketSales);

        List<TicketPriceResponse> ticketPrices =
                getTicketPrices(ticketSales);

        return new ConcertDetailResponse(
                concertInfo,
                sessions,
                ticketPrices,
                ticketSchedules,
                sources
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
            List<TicketSale> ticketSales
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
                        ticket.getSaleUrl(),
                        ticket.getConditions()
                ))
                .toList();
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
}