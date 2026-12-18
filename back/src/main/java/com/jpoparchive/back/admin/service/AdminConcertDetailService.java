package com.jpoparchive.back.admin.service;

import com.jpoparchive.back.common.exception.BusinessException;
import com.jpoparchive.back.common.exception.ErrorCode;
import com.jpoparchive.back.concert.entity.Concert;
import com.jpoparchive.back.concert.entity.ConcertSource;
import com.jpoparchive.back.concert.entity.TicketSale;
import com.jpoparchive.back.concert.repository.ConcertArtistRepository;
import com.jpoparchive.back.concert.repository.ConcertRepository;
import com.jpoparchive.back.concert.repository.ConcertSessionRepository;
import com.jpoparchive.back.concert.repository.ConcertSourceRepository;
import com.jpoparchive.back.concert.repository.TicketSaleRepository;
import com.jpoparchive.back.concert.util.TicketTypeResolver;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import tools.jackson.databind.ObjectMapper;

import java.security.MessageDigest;
import java.security.NoSuchAlgorithmException;
import java.time.LocalDate;
import java.time.LocalDateTime;
import java.time.LocalTime;
import java.time.ZoneOffset;
import java.util.Comparator;
import java.util.HexFormat;
import java.util.List;
import java.util.Set;

@Service
@RequiredArgsConstructor
@Transactional(readOnly = true)
public class AdminConcertDetailService {

    private static final Set<String> COLLECTED_SOURCES =
            Set.of("MELON", "TICKETLINK", "NOL");

    private final ConcertRepository concertRepository;
    private final ConcertArtistRepository artistRepository;
    private final ConcertSessionRepository sessionRepository;
    private final TicketSaleRepository ticketRepository;
    private final ConcertSourceRepository sourceRepository;
    private final ObjectMapper objectMapper;

    public DetailResponse getDetail(Integer concertId) {
        Concert concert = concertRepository.findById(concertId)
                .orElseThrow(() -> new BusinessException(ErrorCode.NOT_FOUND));

        List<Artist> artists = artistRepository.findByConcert_ConcertId(concertId).stream()
                .sorted(Comparator.comparing(artist -> artist.getConcertArtistId()))
                .map(artist -> new Artist(
                        artist.getConcertArtistId(), artist.getArtistId(),
                        artist.getArtistName(), artist.getLinkStatus()
                ))
                .toList();

        var sessionRows = sessionRepository.findByConcert_ConcertId(concertId);
        List<Session> sessions = sessionRows.stream()
                .map(session -> new Session(
                        session.getSessionId(), session.getConcertDate(), session.getStartTime(),
                        kst(session.getEndAt()), session.getVenueName(),
                        session.getRegion(), canonicalStatus(session.getStatus())
                ))
                .sorted(Comparator.comparing(Session::concertDate)
                        .thenComparing(Session::startTime,
                                Comparator.nullsLast(Comparator.naturalOrder()))
                        .thenComparing(Session::sessionId))
                .toList();

        List<TicketSale> ticketRows = ticketRepository.findByConcert_ConcertId(concertId).stream()
                .sorted(Comparator.comparing(TicketSale::getTicketSaleId))
                .toList();

        List<TicketSchedule> ticketSchedules = ticketRows.stream()
                .map(ticket -> new TicketSchedule(
                        ticket.getTicketSaleId(),
                        ticket.getSession() == null ? null : ticket.getSession().getSessionId(),
                        TicketTypeResolver.resolve(ticket.getSaleType()),
                        kst(ticket.getStartAt()), kst(ticket.getEndAt()),
                        ticket.getVendor(), ticket.getSaleUrl(), ticket.getConditions(),
                        canonicalStatus(ticket.getStatus())
                ))
                .toList();

        List<TicketPrice> ticketPrices = ticketRows.stream()
                .filter(ticket -> ticket.getPrices() != null)
                .flatMap(ticket -> ticket.getPrices().stream()
                        .map(price -> new TicketPrice(
                                ticket.getTicketSaleId(), price.seatType(), price.price(), "KRW"
                        )))
                .toList();

        List<Source> sources = sourceRepository.findByConcert_ConcertId(concertId).stream()
                .sorted(Comparator.comparing(ConcertSource::getSourceId))
                .map(source -> new Source(source.getSourceName(), source.getOriginalUrl()))
                .toList();

        Source primarySource = sources.isEmpty() ? null : sources.get(0);


        ConcertInfo info = new ConcertInfo(
                concert.getConcertId(), concert.getName(), concert.getSubtitle(), concert.getTourName(),
                concert.getPeriodStart(), concert.getPeriodEnd(), concert.getVenueName(),
                concert.getRegion(), concert.getVenueAddress(), concert.getOrganizer(),
                concert.getImageUrl(), canonicalStatus(concert.getStatus()), artists,
                primarySource == null ? null : primarySource.source(),
                primarySource == null ? null : primarySource.sourceUrl(),
                concert.isAutoUpdate()
        );

        String editVersion = createEditVersion(info, sessions, ticketSchedules, ticketPrices, sources);
        return new DetailResponse(editVersion, info, sessions, ticketSchedules, ticketPrices, sources);
    }

    private String createEditVersion(
            ConcertInfo concert, List<Session> sessions, List<TicketSchedule> schedules,
            List<TicketPrice> prices, List<Source> sources
    ) {
        byte[] snapshot = objectMapper.writeValueAsBytes(
                List.of(concert, sessions, schedules, prices, sources)
        );

        try {
            byte[] hash = MessageDigest.getInstance("SHA-256").digest(snapshot);
            return HexFormat.of().formatHex(hash);
        } catch (NoSuchAlgorithmException e) {
            throw new IllegalStateException("SHA-256 is unavailable", e);
        }
    }

    private static String kst(LocalDateTime value) {
        return value == null ? null : value.atOffset(ZoneOffset.ofHours(9)).toString();
    }

    private static String canonicalStatus(String status) {
        return "CANCELLED".equals(status) ? "CANCELED" : status;
    }

    public record DetailResponse(
            String editVersion, ConcertInfo concert, List<Session> sessions,
            List<TicketSchedule> ticketSchedules, List<TicketPrice> ticketPrices,
            List<Source> sources
    ) {}

    public record ConcertInfo(
            Integer concertId, String title, String subtitle, String tourName,
            LocalDate startDate, LocalDate endDate, String venue, String region,
            String address, String organizer, String imageUrl, String status,
            List<Artist> artists, String source, String sourceUrl, boolean autoUpdate
    ) {}

    public record Artist(Integer concertArtistId, String artistId, String name, String linkStatus) {}

    public record Session(
            Integer sessionId, LocalDate concertDate, LocalTime startTime,
            String endAt, String venue, String region, String status
    ) {}

    public record TicketSchedule(
            Integer ticketScheduleId, Integer sessionId, String ticketType,
            String startAt, String endAt, String provider, String ticketUrl,
            String conditions, String status
    ) {}

    public record TicketPrice(Integer ticketScheduleId, String seatType, Integer price, String currency) {}

    public record Source(String source, String sourceUrl) {}
}