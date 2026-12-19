package com.jpoparchive.back.concert.service;

import com.jpoparchive.back.concert.dto.response.*;
import com.jpoparchive.back.concert.entity.*;
import com.jpoparchive.back.concert.repository.*;
import com.jpoparchive.back.concert.util.ConcertStatusResolver;
import com.jpoparchive.back.concert.util.TicketTypeResolver;
import com.jpoparchive.back.member.repository.FavoriteRepository;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import com.jpoparchive.back.review.entity.ReviewType;
import com.jpoparchive.back.review.repository.ReviewRepository;

import java.time.LocalDateTime;
import java.time.OffsetDateTime;
import java.time.ZoneId;
import java.time.ZoneOffset;
import java.util.Comparator;
import java.util.HashSet;
import java.util.List;
import java.util.Objects;
import java.util.Set;
import java.util.stream.Collectors;

@Service
@RequiredArgsConstructor
@Transactional(readOnly = true)
public class HomeSummaryService {

    private final TicketSaleRepository ticketSaleRepository;
    private final ConcertSessionRepository sessionRepository;
    private final ConcertArtistRepository artistRepository;
    private final ReviewRepository reviewRepository;
    private final FavoriteRepository favoriteRepository;

    // 메인 화면 요약 조회
    public HomeSummaryResponse getHomeSummary(Long memberId) {

        LocalDateTime now =
                LocalDateTime.now(ZoneId.of("Asia/Seoul"));
        Set<Integer> favoriteConcertIds = getFavoriteConcertIds(memberId);

        return new HomeSummaryResponse(
                getUpcomingTickets(now, favoriteConcertIds),
                getUpcomingConcerts(now, favoriteConcertIds),
                getRecentReviews(memberId)
        );
    }

    private Set<Integer> getFavoriteConcertIds(Long memberId) {
        if (memberId == null) {
            return Set.of();
        }

        List<String> artistIds = favoriteRepository.findArtistIdsByMemberId(memberId);
        return artistIds.isEmpty()
                ? Set.of()
                : Set.copyOf(artistRepository.findConcertIdsByArtistIds(artistIds));
    }

    private List<HomeReviewResponse> getRecentReviews(
            Long memberId
    ) {

        if (memberId == null) {
            return List.of();
        }

        return reviewRepository
                .findTop3ByMember_IdAndReviewTypeOrderByCreatedAtDescReviewIdDesc(
                        memberId,
                        ReviewType.CONCERT
                )
                .stream()
                .map(review -> {

                    String artistName = sessionRepository
                            .findAllById(review.getSessionIds())
                            .stream()
                            .map(session ->
                                    session.getConcert().getConcertId()
                            )
                            .distinct()
                            .map(this::getArtistName)
                            .filter(name -> !name.isBlank())
                            .distinct()
                            .collect(Collectors.joining(", "));

                    return new HomeReviewResponse(
                            review.getReviewId(),
                            review.getTitle(),
                            artistName,
                            null,
                            review.getCreatedAt()
                    );
                })
                .toList();
    }

    // 다가오는 예매 조회
    private List<HomeTicketResponse> getUpcomingTickets(
            LocalDateTime now,
            Set<Integer> favoriteConcertIds
    ) {

        return ticketSaleRepository
                .findByStartAtGreaterThanEqualOrderByStartAtAsc(now)
                .stream()
                .filter(ticket -> !isExcludedStatus(ticket.getConcert().getStatus()))
                .filter(ticket -> ticket.getSession() == null
                        || !isExcludedStatus(ticket.getSession().getStatus()))
                .filter(ticket -> "UPCOMING".equals(
                        ConcertStatusResolver.resolveTicket(
                                ticket.getStatus(),
                                ticket.getStartAt(),
                                ticket.getEndAt()
                        )
                ))
                // 원래 예매 시작 순서를 각 즐겨찾기 그룹 안에서 유지한다.
                .sorted(Comparator.comparing(ticket ->
                        !favoriteConcertIds.contains(ticket.getConcert().getConcertId())))
                .limit(5)
                .map(ticket -> toHomeTicket(ticket, favoriteConcertIds))
                .toList();
    }

    // 다가오는 공연 조회
    private List<HomeConcertResponse> getUpcomingConcerts(
            LocalDateTime now,
            Set<Integer> favoriteConcertIds
    ) {

        Set<Integer> concertIds = new HashSet<>();

        return sessionRepository
                .findByConcertDateGreaterThanEqualOrderByConcertDateAscStartTimeAsc(
                        now.toLocalDate()
                )
                .stream()
                .filter(session -> isUpcomingSession(session, now))
                .filter(session ->
                        concertIds.add(
                                session.getConcert().getConcertId()
                        )
                )
                // 공연마다 가장 이른 회차를 고른 뒤 즐겨찾기를 우선한다.
                .sorted(Comparator.comparing(session ->
                        !favoriteConcertIds.contains(session.getConcert().getConcertId())))
                .limit(5)
                .map(session -> toHomeConcert(session, favoriteConcertIds))
                .toList();
    }

    // 다가오는 공연 회차인지 확인
    private boolean isUpcomingSession(
            ConcertSession session,
            LocalDateTime now
    ) {

        String status = session.getStatus();
        String concertStatus = session.getConcert().getStatus();

        if (isExcludedStatus(status)
                || isExcludedStatus(concertStatus)) {
            return false;
        }

        if (session.getConcertDate().isAfter(now.toLocalDate())) {
            return true;
        }

        return session.getStartTime() != null
                && !session.getStartTime().isBefore(now.toLocalTime());
    }

    // 종료, 취소, 연기된 공연 제외
    private boolean isExcludedStatus(String status) {

        return "ENDED".equals(status)
                || "CANCELED".equals(status)
                || "CANCELLED".equals(status)
                || "POSTPONED".equals(status);
    }

    // 예매 DTO 변환
    private HomeTicketResponse toHomeTicket(TicketSale ticket, Set<Integer> favoriteConcertIds) {

        Concert concert = ticket.getConcert();

        return new HomeTicketResponse(
                ticket.getTicketSaleId(),
                concert.getConcertId(),
                concert.getName(),
                getArtistName(concert.getConcertId()),
                concert.getImageUrl(),
                TicketTypeResolver.resolve(ticket.getSaleType()),
                toOffsetDateTime(ticket.getStartAt()),
                toOffsetDateTime(ticket.getEndAt()),
                ConcertStatusResolver.resolveTicket(
                        ticket.getStatus(),
                        ticket.getStartAt(),
                        ticket.getEndAt()
                ),
                favoriteConcertIds.contains(concert.getConcertId())
        );
    }

    // 공연 DTO 변환
    private HomeConcertResponse toHomeConcert(
            ConcertSession session,
            Set<Integer> favoriteConcertIds
    ) {

        Concert concert = session.getConcert();

        return new HomeConcertResponse(
                concert.getConcertId(),
                concert.getName(),
                getArtistName(concert.getConcertId()),
                concert.getImageUrl(),
                session.getConcertDate(),
                session.getStartTime(),
                session.getVenueName(),
                "UPCOMING",
                favoriteConcertIds.contains(concert.getConcertId())
        );
    }

    // 아티스트 이름 결합
    private String getArtistName(Integer concertId) {

        return artistRepository
                .findByConcert_ConcertId(concertId)
                .stream()
                .map(ConcertArtist::getArtistName)
                .filter(Objects::nonNull)
                .filter(name -> !name.isBlank())
                .distinct()
                .collect(Collectors.joining(", "));
    }

    // 국내 예매 시간대 변환
    private OffsetDateTime toOffsetDateTime(
            LocalDateTime dateTime
    ) {

        if (dateTime == null) {
            return null;
        }

        return dateTime.atOffset(ZoneOffset.ofHours(9));
    }
}
