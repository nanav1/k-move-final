package com.jpoparchive.back.concert.service;

import com.jpoparchive.back.common.exception.BusinessException;
import com.jpoparchive.back.common.exception.ErrorCode;
import com.jpoparchive.back.concert.dto.ConcertResponse;
import com.jpoparchive.back.concert.dto.response.*;
import com.jpoparchive.back.concert.entity.*;
import com.jpoparchive.back.concert.repository.*;
import com.jpoparchive.back.concert.util.ConcertStatusResolver;
import com.jpoparchive.back.concert.util.TicketTypeResolver;
import com.jpoparchive.back.member.repository.FavoriteRepository;
import com.jpoparchive.back.review.repository.ReviewRepository;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.time.LocalDate;
import java.time.LocalDateTime;
import java.time.OffsetDateTime;
import java.time.ZoneId;
import java.time.ZoneOffset;
import java.util.ArrayList;
import java.util.Comparator;
import java.util.HashSet;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.Objects;
import java.util.Set;

@Service
@RequiredArgsConstructor
@Transactional(readOnly = true)
public class ConcertQueryService {

    private final ConcertRepository concertRepository;
    private final ConcertArtistRepository artistRepository;
    private final ConcertSessionRepository sessionRepository;
    private final ConcertSourceRepository sourceRepository;
    private final TicketSaleRepository ticketSaleRepository;
    private final FavoriteRepository favoriteRepository;
    private final ReviewRepository reviewRepository;

    // 공연 및 예매 일정 조회
    public ConcertListResponse getConcertList(
            LocalDate startDate,
            LocalDate endDate,
            Long memberId
    ) {
        List<ConcertEventResponse> events = new ArrayList<>();

        Set<String> favoriteArtistIds = memberId == null
                ? Set.of()
                : new HashSet<>(favoriteRepository.findArtistIdsByMemberId(memberId));

        List<ConcertSession> sessions = sessionRepository
                .findByConcertDateGreaterThanEqualAndConcertDateLessThan(
                        startDate, endDate
                );

        Set<Integer> reviewedSessionIds = getReviewedSessionIds(memberId, sessions);

        for (ConcertSession session : sessions) {
            events.add(toConcertEvent(session, favoriteArtistIds, reviewedSessionIds));
        }

        List<TicketSale> ticketSales = ticketSaleRepository
                .findByStartAtGreaterThanEqualAndStartAtLessThan(
                        startDate.atStartOfDay(),
                        endDate.atStartOfDay()
                );

        for (TicketSale ticketSale : ticketSales) {
            events.add(toTicketEvent(ticketSale, favoriteArtistIds));
        }

        events.sort(
                Comparator.comparing(ConcertEventResponse::date)
                        .thenComparing(
                                ConcertEventResponse::startTime,
                                Comparator.nullsLast(Comparator.naturalOrder())
                        )
                        .thenComparing(ConcertEventResponse::eventId)
        );

        return new ConcertListResponse(events);
    }

    private Set<Integer> getReviewedSessionIds(
            Long memberId,
            List<ConcertSession> sessions
    ) {
        if (memberId == null || sessions.isEmpty()) {
            return Set.of();
        }

        List<Integer> sessionIds = sessions.stream()
                .map(ConcertSession::getSessionId)
                .toList();

        return new HashSet<>(reviewRepository.findReviewedSessionIds(memberId, sessionIds));
    }

    // 공연 회차를 캘린더 DTO로 변환
    private ConcertEventResponse toConcertEvent(
            ConcertSession session,
            Set<String> favoriteArtistIds,
            Set<Integer> reviewedSessionIds
    ) {
        Concert concert = session.getConcert();
        List<ConcertArtistResponse> artists = getArtists(concert.getConcertId());

        return new ConcertEventResponse(
                "session:" + session.getSessionId(),
                "CONCERT",
                concert.getConcertId(),
                session.getSessionId(),
                null,
                concert.getName(),
                artists,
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
                isFavoriteConcert(artists, favoriteArtistIds),
                reviewedSessionIds.contains(session.getSessionId())
        );
    }

    // 예매 일정을 캘린더 DTO로 변환
    private ConcertEventResponse toTicketEvent(
            TicketSale ticketSale,
            Set<String> favoriteArtistIds
    ) {
        Concert concert = ticketSale.getConcert();
        List<ConcertArtistResponse> artists = getArtists(concert.getConcertId());

        return new ConcertEventResponse(
                "ticket:" + ticketSale.getTicketSaleId(),
                "TICKET",
                concert.getConcertId(),
                null,
                ticketSale.getTicketSaleId(),
                concert.getName(),
                artists,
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
                isFavoriteConcert(artists, favoriteArtistIds),
                false
        );
    }

    private boolean isFavoriteConcert(
            List<ConcertArtistResponse> artists,
            Set<String> favoriteArtistIds
    ) {
        return artists.stream()
                .map(ConcertArtistResponse::artistId)
                .filter(Objects::nonNull)
                .anyMatch(favoriteArtistIds::contains);
    }

    // 출연 아티스트 조회 및 DTO 변환
    private List<ConcertArtistResponse> getArtists(Integer concertId) {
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
                .orElseThrow(() -> new BusinessException(ErrorCode.NOT_FOUND));

        List<ConcertArtistResponse> artists = getArtists(concertId);

        List<ConcertSource> sourceEntities = sourceRepository
                .findByConcert_ConcertId(concertId);

        List<ConcertSourceResponse> sources = sourceEntities.stream()
                .map(source -> new ConcertSourceResponse(
                        source.getSourceName(),
                        source.getOriginalUrl()
                ))
                .toList();

        ConcertSourceResponse primarySource = sources.isEmpty()
                ? null
                : sources.get(0);

        // 외부 세트리스트 식별자 조회
        String setlistId = sourceEntities.stream()
                .filter(source -> "setlist.fm".equalsIgnoreCase(source.getSourceName()))
                .map(ConcertSource::getExternalNoticeId)
                .filter(Objects::nonNull)
                .findFirst()
                .orElse(null);

        List<ConcertSessionResponse> sessions = getSessions(concertId);

        ConcertSession firstSession = sessions.isEmpty()
                ? null
                : sessionRepository.findById(sessions.get(0).sessionId()).orElse(null);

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
                concert.getPeriodEnd(),
                setlistId,
                firstSession == null ? concert.getRegion() : firstSession.getRegion(),
                firstSession == null ? null : firstSession.getCountry(),
                null
        );

        List<TicketSale> ticketSales = ticketSaleRepository
                .findByConcert_ConcertId(concertId);

        List<TicketScheduleResponse> ticketSchedules =
                getTicketSchedules(ticketSales, sourceEntities);
        List<TicketPriceResponse> ticketPrices = getTicketPrices(ticketSales);

        return new ConcertDetailResponse(
                concertInfo,
                sessions,
                ticketPrices,
                ticketSchedules,
                sources,
                // DB 공연의 세트리스트는 회차별 API로 조회
                null
        );
    }

    // 공연 회차 조회
    private List<ConcertSessionResponse> getSessions(Integer concertId) {
        List<ConcertSession> sessions = sessionRepository
                .findByConcert_ConcertId(concertId)
                .stream()
                .sorted(
                        Comparator.comparing(ConcertSession::getConcertDate)
                                .thenComparing(
                                        ConcertSession::getStartTime,
                                        Comparator.nullsLast(Comparator.naturalOrder())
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

    private String resolveTicketUrl(TicketSale ticket, List<ConcertSource> sources) {
        String saleUrl = ticket.getSaleUrl();
        if (saleUrl != null && !saleUrl.isBlank()) {
            return saleUrl;
        }

        return sources.stream()
                .filter(source -> source.getSourceName().equals(ticket.getVendor()))
                .map(ConcertSource::getOriginalUrl)
                .filter(url -> url != null && !url.isBlank())
                .findFirst()
                .orElse(null);
    }

    // 예매 가격 조회
    private List<TicketPriceResponse> getTicketPrices(List<TicketSale> ticketSales) {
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
    public com.jpoparchive.back.concert.dto.ConcertListResponse getUpcomingArtistConcerts(
            String artistId,
            int page,
            int limit,
            String countryCode
    ) {
        LocalDate today = LocalDate.now(ZoneId.of("Asia/Seoul"));

        List<ConcertSession> sessions = sessionRepository.findUpcomingByArtistId(
                artistId,
                today,
                countryCode
        );

        // 동일 공연의 여러 회차를 하나의 공연으로 통합
        Map<Integer, ConcertSession> uniqueConcerts = new LinkedHashMap<>();

        for (ConcertSession session : sessions) {
            uniqueConcerts.putIfAbsent(session.getConcert().getConcertId(), session);
        }

        int total = uniqueConcerts.size();
        long offset = (long) (page - 1) * limit;

        List<ConcertResponse> items = uniqueConcerts.values()
                .stream()
                .skip(offset)
                .limit(limit)
                .map(session -> toUpcomingConcert(session, artistId))
                .toList();

        return new com.jpoparchive.back.concert.dto.ConcertListResponse(
                items,
                page,
                total,
                offset + items.size() < total
        );
    }

    // 예정 공연을 아티스트별 공연 목록 DTO로 변환
    private ConcertResponse toUpcomingConcert(ConcertSession session, String artistId) {
        Concert concert = session.getConcert();
        List<ConcertArtistResponse> artists = getArtists(concert.getConcertId());

        ConcertArtistResponse mainArtist = artists.stream()
                .filter(artist -> artistId.equals(artist.artistId()))
                .findFirst()
                .orElse(null);

        List<ConcertResponse.ArtistSummary> artistSummaries = artists.stream()
                .map(artist -> new ConcertResponse.ArtistSummary(
                        artist.artistId(),
                        artist.name()
                ))
                .toList();

        return new ConcertResponse(
                concert.getConcertId().longValue(),
                null,
                concert.getName(),
                artistId,
                mainArtist == null ? null : mainArtist.name(),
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