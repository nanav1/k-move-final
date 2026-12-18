package com.jpoparchive.back.admin.service;

import com.jpoparchive.back.admin.dto.AdminConcertUpdateRequest;
import com.jpoparchive.back.admin.service.AdminActionService.ConcertChange;
import com.jpoparchive.back.common.exception.BusinessException;
import com.jpoparchive.back.common.exception.ErrorCode;
import com.jpoparchive.back.concert.dto.collection.SeatPriceDto;
import com.jpoparchive.back.concert.entity.ConcertArtist;
import com.jpoparchive.back.concert.entity.ConcertSession;
import com.jpoparchive.back.concert.entity.TicketSale;
import com.jpoparchive.back.concert.repository.ConcertArtistRepository;
import com.jpoparchive.back.concert.repository.ConcertRepository;
import com.jpoparchive.back.concert.repository.ConcertSessionRepository;
import com.jpoparchive.back.concert.repository.TicketSaleRepository;
import com.jpoparchive.back.concert.util.TicketTypeResolver;
import com.jpoparchive.back.member.security.MemberPrincipal;
import com.jpoparchive.back.music.service.ArtistService;
import com.jpoparchive.back.notification.entity.PendingNotificationEvent.Kind;
import com.jpoparchive.back.notification.service.NotificationService;
import lombok.RequiredArgsConstructor;
import org.springframework.dao.DataIntegrityViolationException;
import org.springframework.jdbc.core.namedparam.NamedParameterJdbcTemplate;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Isolation;
import org.springframework.transaction.annotation.Transactional;

import com.jpoparchive.back.admin.dto.AdminConcertCreateRequest;
import com.jpoparchive.back.concert.entity.Concert;
import com.jpoparchive.back.concert.entity.ConcertSource;
import com.jpoparchive.back.concert.repository.ConcertSourceRepository;

import java.net.URI;
import java.time.LocalDateTime;
import java.time.LocalTime;
import java.time.OffsetDateTime;
import java.time.ZoneId;
import java.time.ZoneOffset;
import java.util.*;
import java.util.function.Function;
import java.util.function.Supplier;
import java.util.stream.Collectors;

@Service
@RequiredArgsConstructor
public class AdminConcertUpdateService {

    private static final ZoneOffset KST = ZoneOffset.ofHours(9);

    private final ConcertRepository concertRepository;
    private final ConcertSessionRepository sessionRepository;
    private final ConcertArtistRepository artistRepository;
    private final TicketSaleRepository ticketRepository;
    private final AdminConcertDetailService detailService;
    private final AdminActionService actionService;
    private final ArtistService artistService;
    private final NotificationService notificationService;
    private final NamedParameterJdbcTemplate jdbc;
    private final ConcertSourceRepository sourceRepository;

    @Transactional(isolation = Isolation.READ_COMMITTED)
    public AdminConcertUpdateRequest.Result create(
            MemberPrincipal principal, AdminConcertCreateRequest request
    ) {
        actionService.requireAdminAccess(principal);

        for (var source : request.sources()) {
            checkUrl(source.sourceUrl());
        }

        Concert concert = new Concert();
        concert.setStatus("UNKNOWN");
        Integer id = concertRepository.saveAndFlush(concert).getConcertId();

        var fields = new AdminConcertUpdateRequest(
                null, request.concert(), request.autoUpdate(),
                request.sessions(), request.ticketSchedules(),
                List.of(), List.of(), List.of()
        );
        var result = persist(id, principal, fields, true);

        LocalDateTime now = LocalDateTime.now(ZoneId.of("Asia/Seoul"));
        for (var input : request.sources()) {
            ConcertSource source = new ConcertSource();
            source.setConcert(concert);
            source.setSourceName(input.source());
            source.setOriginalUrl(input.sourceUrl());
            source.setFirstCollectedAt(now);
            source.setLastCollectedAt(now);
            sourceRepository.save(source);
        }

        actionService.recordConcertCreated(principal, id);
        return result;
    }

    @Transactional(isolation = Isolation.READ_COMMITTED)
    public AdminConcertUpdateRequest.Result update(
            Integer id, MemberPrincipal principal, AdminConcertUpdateRequest request
    ) {
        actionService.requireAdminAccess(principal);
        return persist(id, principal, request, false);
    }

    private AdminConcertUpdateRequest.Result persist(
            Integer id, MemberPrincipal principal, AdminConcertUpdateRequest request,
            boolean creating
    ) {
        Set<String> artistIds = new HashSet<>();
        for (var artist : request.concert().artists()) {
            if (artist.artistId() != null) {
                String artistId = artist.artistId().toLowerCase(Locale.ROOT);
                require(artistIds.add(artistId));
                artistService.ensureArtist(artistId);
            }
        }

        var concert = concertRepository.findByIdForUpdate(id)
                .orElseThrow(() -> new BusinessException(ErrorCode.NOT_FOUND));

        var before = creating ? null : detailService.getDetail(id);
        if (!creating && !before.editVersion().equals(request.editVersion())) {
            throw new BusinessException(ErrorCode.CONFLICT);
        }

        var info = request.concert();
        require(info.startDate() == null || info.endDate() == null
                || !info.startDate().isAfter(info.endDate()));
        checkUrl(info.imageUrl());

        boolean autoUpdate = request.autoUpdate();
        var concertProtection = concert.getProtectedFields();
        protect(concertProtection, autoUpdate, "name", concert.getName(), info.title());
        protect(concertProtection, autoUpdate, "venue_name", concert.getVenueName(), info.venue());
        protect(concertProtection, autoUpdate, "image_url", concert.getImageUrl(), info.imageUrl());
        protect(concertProtection, autoUpdate, "period_start", concert.getPeriodStart(), info.startDate());
        protect(concertProtection, autoUpdate, "period_end", concert.getPeriodEnd(), info.endDate());

        concert.setName(info.title());
        concert.setSubtitle(info.subtitle());
        concert.setTourName(info.tourName());
        concert.setPeriodStart(info.startDate());
        concert.setPeriodEnd(info.endDate());
        concert.setVenueName(info.venue());
        concert.setRegion(info.region());
        concert.setVenueAddress(info.address());
        concert.setOrganizer(info.organizer());
        concert.setImageUrl(info.imageUrl());
        concert.setStatus(info.status());
        concert.setAutoUpdate(autoUpdate);

        var artists = index(artistRepository.findByConcert_ConcertId(id), ConcertArtist::getConcertArtistId);
        var sessions = index(sessionRepository.findByConcert_ConcertId(id), ConcertSession::getSessionId);
        var tickets = index(ticketRepository.findByConcert_ConcertId(id), TicketSale::getTicketSaleId);
        var remainingSessions = new HashMap<Integer, ConcertSession>();
        var newSessions = new HashMap<String, ConcertSession>();

        for (var input : info.artists()) {
            var row = take(artists, input.concertArtistId(), ConcertArtist::new);
            row.setConcert(concert);
            row.setArtistName(input.name());
            row.setArtistId(input.artistId() == null ? null
                    : input.artistId().toLowerCase(Locale.ROOT));
            row.setLinkStatus(row.getArtistId() == null ? "UNLINKED" : "LINKED");
            artistRepository.save(row);
        }

        for (var input : request.sessions()) {
            var row = take(sessions, input.sessionId(), ConcertSession::new);
            var endAt = local(input.endAt());
            require(endAt == null || !endAt.isBefore(input.concertDate().atTime(
                    input.startTime() == null ? LocalTime.MIDNIGHT : input.startTime()
            )));
            row.setConcert(concert);
            protect(row.getProtectedFields(), autoUpdate, "concert_date",
                    row.getConcertDate(), input.concertDate());
            protect(row.getProtectedFields(), autoUpdate, "start_time",
                    row.getStartTime(), input.startTime());
            protect(row.getProtectedFields(), autoUpdate, "end_at", row.getEndAt(), endAt);
            row.setConcertDate(input.concertDate());
            row.setStartTime(input.startTime());
            row.setEndAt(endAt);
            row.setVenueName(input.venue());
            row.setRegion(input.region());
            row.setStatus(input.status());
            if (autoUpdate) row.getProtectedFields().clear();

            row = sessionRepository.save(row);
            if (input.sessionId() == null) {
                require(input.clientKey() != null && !input.clientKey().isBlank()
                        && newSessions.putIfAbsent(input.clientKey(), row) == null);
            } else {
                require(input.clientKey() == null);
                remainingSessions.put(input.sessionId(), row);
            }
        }

        for (var input : request.ticketSchedules()) {
            var row = take(tickets, input.ticketScheduleId(), TicketSale::new);
            require(input.sessionId() == null || input.sessionKey() == null);
            ConcertSession session = input.sessionId() != null
                    ? remainingSessions.get(input.sessionId())
                    : input.sessionKey() == null ? null : newSessions.get(input.sessionKey());
            require((input.sessionId() == null && input.sessionKey() == null) || session != null);

            var startAt = local(input.startAt());
            var endAt = local(input.endAt());
            require(startAt == null || endAt == null || !startAt.isAfter(endAt));
            checkUrl(input.ticketUrl());

            Set<String> seatTypes = new HashSet<>();
            for (var price : input.prices()) require(seatTypes.add(price.seatType()));
            var prices = input.prices().stream()
                    .map(price -> new SeatPriceDto(price.seatType(), price.price()))
                    .toList();

            row.setConcert(concert);
            row.setSession(session);
            if (!Objects.equals(TicketTypeResolver.resolve(row.getSaleType()), input.ticketType())) {
                row.setSaleType(input.ticketType());
            }
            var ticketProtection = row.getProtectedFields();
            protect(ticketProtection, autoUpdate, "start_at", row.getStartAt(), startAt);
            protect(ticketProtection, autoUpdate, "end_at", row.getEndAt(), endAt);
            protect(ticketProtection, autoUpdate, "sale_url", row.getSaleUrl(), input.ticketUrl());
            protect(ticketProtection, autoUpdate, "prices",
                    row.getPrices() == null ? List.of() : row.getPrices(), prices);

            row.setStartAt(startAt);
            row.setEndAt(endAt);
            row.setVendor(input.provider());
            row.setSaleUrl(input.ticketUrl());
            row.setConditions(input.conditions());
            row.setStatus(input.status());
            row.setPrices(new ArrayList<>(prices));
            if (autoUpdate) row.getProtectedFields().clear();
            ticketRepository.save(row);
        }

        require(artists.keySet().equals(new HashSet<>(request.removedConcertArtistIds())));
        require(sessions.keySet().equals(new HashSet<>(request.removedSessionIds())));
        require(tickets.keySet().equals(new HashSet<>(request.removedTicketScheduleIds())));

        if (!sessions.isEmpty()) {
            Integer referenced = jdbc.queryForObject(
                    "SELECT COUNT(*) FROM review_sessions WHERE session_id IN (:ids)",
                    Map.of("ids", sessions.keySet()), Integer.class
            );
            if (referenced != null && referenced > 0) {
                throw new BusinessException(ErrorCode.CONFLICT);
            }
        }

        if (autoUpdate) concert.getProtectedFields().clear();

        try {
            // 예매의 회차 참조를 먼저 정리한 뒤 회차를 삭제한다.
            ticketRepository.deleteAll(tickets.values());
            ticketRepository.flush();
            artistRepository.deleteAll(artists.values());
            sessionRepository.deleteAll(sessions.values());
            sessionRepository.flush();
        } catch (DataIntegrityViolationException e) {
            // MySQL에서 세트리스트 등 연결 기록이 남은 회차는 삭제하지 않는다.
            throw new BusinessException(ErrorCode.CONFLICT);
        }

        if (creating) {
            return new AdminConcertUpdateRequest.Result(id);
        }

        var after = detailService.getDetail(id);
        Set<ConcertChange> changes = EnumSet.noneOf(ConcertChange.class);
        if (!before.concert().equals(after.concert())) changes.add(ConcertChange.CONCERT_INFO);
        if (!before.concert().artists().equals(after.concert().artists())) changes.add(ConcertChange.ARTIST_LINK);
        if (!before.concert().status().equals(after.concert().status())) changes.add(ConcertChange.STATUS);
        if (before.concert().autoUpdate() != after.concert().autoUpdate()) changes.add(ConcertChange.AUTO_UPDATE);
        if (!before.sessions().equals(after.sessions())) changes.add(ConcertChange.SESSION);
        if (!before.ticketSchedules().equals(after.ticketSchedules())
                || !before.ticketPrices().equals(after.ticketPrices())) changes.add(ConcertChange.TICKET);
        actionService.recordConcertUpdated(principal, id, changes);
        queueChanges(id, before, after);
        return new AdminConcertUpdateRequest.Result(id);
    }

    private void queueChanges(
            Integer id, AdminConcertDetailService.DetailResponse before,
            AdminConcertDetailService.DetailResponse after
    ) {
        var previous = before.concert();
        var current = after.concert();
        boolean canceled = "CANCELED".equals(current.status());
        boolean postponed = !previous.status().equals(current.status())
                && "POSTPONED".equals(current.status());

        if (canceled && !"CANCELED".equals(previous.status())) {
            queue(Kind.CONCERT_CANCELLED, id, null);
        } else if (!canceled && (postponed
                || !Objects.equals(previous.startDate(), current.startDate())
                || !Objects.equals(previous.endDate(), current.endDate())
                || !sessionDates(before.sessions()).equals(sessionDates(after.sessions())))) {
            queue(Kind.CONCERT_CHANGED, id, null);
        }

        var pastTickets = index(before.ticketSchedules(),
                AdminConcertDetailService.TicketSchedule::ticketScheduleId);
        for (var ticket : after.ticketSchedules()) {
            var past = pastTickets.get(ticket.ticketScheduleId());
            if (past == null) continue;
            if ("CANCELED".equals(ticket.status()) && !"CANCELED".equals(past.status())) {
                queue(Kind.TICKET_CANCELLED, id, ticket.ticketScheduleId());
            } else if (!"CANCELED".equals(ticket.status())
                    && (!Objects.equals(past.startAt(), ticket.startAt())
                    || !Objects.equals(past.endAt(), ticket.endAt()))) {
                queue(Kind.TICKET_CHANGED, id, ticket.ticketScheduleId());
            }
        }
    }

    private List<List<String>> sessionDates(List<AdminConcertDetailService.Session> sessions) {
        return sessions.stream().map(session -> List.of(
                session.concertDate().toString(), String.valueOf(session.startTime()),
                String.valueOf(session.endAt()), session.status()
        )).toList();
    }

    private void queue(Kind kind, Integer concertId, Integer ticketId) {
        notificationService.queueConcertEvent(
                kind.name() + ":" + UUID.randomUUID(), kind, concertId, ticketId,
                LocalDateTime.now(ZoneId.of("Asia/Seoul"))
        );
    }

    private static <T> Map<Integer, T> index(List<T> rows, Function<T, Integer> id) {
        return rows.stream().collect(Collectors.toMap(id, Function.identity()));
    }

    private static <T> T take(Map<Integer, T> rows, Integer id, Supplier<T> create) {
        if (id == null) return create.get();
        T row = rows.remove(id);
        require(row != null);
        return row;
    }

    private static LocalDateTime local(OffsetDateTime value) {
        return value == null ? null : value.withOffsetSameInstant(KST).toLocalDateTime();
    }

    private static void checkUrl(String value) {
        if (value == null) return;
        URI uri;
        try {
            uri = URI.create(value);
        } catch (IllegalArgumentException e) {
            throw new BusinessException(ErrorCode.BAD_REQUEST);
        }
        require(uri.getHost() != null && uri.getRawUserInfo() == null
                && ("https".equalsIgnoreCase(uri.getScheme())
                || "http".equalsIgnoreCase(uri.getScheme())));
    }

    private static void protect(
            List<String> fields, boolean autoUpdate, String field,
            Object oldValue, Object newValue
    ) {
        if (!autoUpdate && !Objects.equals(oldValue, newValue) && !fields.contains(field)) {
            fields.add(field);
        }
    }

    private static void require(boolean valid) {
        if (!valid) throw new BusinessException(ErrorCode.BAD_REQUEST);
    }
}