package com.jpoparchive.back.concert.service;

import com.jpoparchive.back.concert.dto.collection.ConcertCollectionDto;
import com.jpoparchive.back.concert.dto.collection.ConcertSessionDto;
import com.jpoparchive.back.concert.dto.collection.TicketScheduleDto;
import com.jpoparchive.back.concert.entity.*;
import com.jpoparchive.back.concert.repository.*;
import com.jpoparchive.back.notification.entity.PendingNotificationEvent.Kind;
import com.jpoparchive.back.notification.service.NotificationService;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.transaction.annotation.Isolation;
import com.jpoparchive.back.concert.dto.collection.SeatPriceDto;


import java.util.HashSet;
import java.util.Locale;
import java.util.Set;

import java.time.LocalDate;
import java.time.LocalDateTime;
import java.time.ZoneId;
import java.util.List;
import java.util.Objects;
import java.util.UUID;

@Slf4j
@Service
@RequiredArgsConstructor
public class ConcertSaveService {

    private final ConcertRepository concertRepository;
    private final ConcertArtistRepository artistRepository;
    private final ConcertSessionRepository sessionRepository;
    private final ConcertSourceRepository sourceRepository;
    private final TicketSaleRepository ticketSaleRepository;
    private final ConcertArtistMatchingService artistMatchingService;

    private final NotificationService notificationService;

    @Transactional(isolation = Isolation.READ_COMMITTED)
    public Integer save(ConcertCollectionDto dto) {
        return saveWithResult(dto).concertId();
    }

    public record SaveResult(Integer concertId, boolean inserted) {}

    @Transactional(isolation = Isolation.READ_COMMITTED)
    public SaveResult saveWithResult(ConcertCollectionDto dto) {

        validate(dto);

        // 동일 출처의 기존 공연 확인
        ConcertSource existingSource = findExistingSource(dto);

        if (existingSource != null) {
            return new SaveResult(updateConcert(existingSource, dto), false);
        }

        return insertConcert(dto, true);
    }

    @Transactional(isolation = Isolation.READ_COMMITTED)
    public SaveResult insertMissingFromCatalog(ConcertCollectionDto dto) {
        validate(dto);
        if (!hasText(dto.externalProductId())) {
            throw new IllegalArgumentException("초기 수집에는 상품 번호가 필요합니다.");
        }

        ConcertSource existingSource = findExistingSource(dto);
        if (existingSource != null) {
            return new SaveResult(existingSource.getConcert().getConcertId(), false);
        }

        LocalDate first = collectionPeriodStart(dto);
        LocalDate last = collectionPeriodEnd(dto);
        if (first != null && last != null
                && sourceRepository.countOverlappingConcertsWithoutProductId(
                        dto.sourceName(), dto.title(), first, last
                ) > 0) {
            throw new IllegalStateException("상품 번호가 없는 기존 공연과 제목 및 기간이 겹칩니다.");
        }

        return insertConcert(dto, false);
    }

    @Transactional(isolation = Isolation.READ_COMMITTED)
    public void linkExistingMelonProductId(String noticeId, String productId) {
        if (!hasText(noticeId) || !hasText(productId)) {
            throw new IllegalArgumentException("멜론 공지 번호와 상품 번호가 필요합니다.");
        }

        List<ConcertSource> notices =
                sourceRepository.findBySourceNameAndExternalNoticeId("MELON", noticeId);
        if (notices.size() != 1) {
            throw new IllegalStateException("멜론 공지에 연결된 공연을 하나로 확인할 수 없습니다.");
        }

        ConcertSource source = notices.get(0);
        concertRepository.findByIdForUpdate(source.getConcert().getConcertId()).orElseThrow();

        if (hasText(source.getExternalProductId())
                && !productId.equals(source.getExternalProductId())) {
            throw new IllegalStateException("멜론 공지에 다른 상품 번호가 이미 연결되어 있습니다.");
        }

        boolean usedByAnotherSource = sourceRepository
                .findBySourceNameAndExternalProductId("MELON", productId)
                .stream()
                .anyMatch(other -> !Objects.equals(other.getSourceId(), source.getSourceId()));
        if (usedByAnotherSource) {
            throw new IllegalStateException("멜론 상품 번호가 다른 공연 출처에 연결되어 있습니다.");
        }

        source.setExternalProductId(productId);
        sourceRepository.save(source);
    }

    private SaveResult insertConcert(ConcertCollectionDto dto, boolean notifyNewConcert) {

        // 공연 정보 저장
        Concert concert = saveConcert(dto);

        // 출연 아티스트 저장
        saveArtists(concert, dto);

        // 공연 회차 저장
        saveSessions(concert, dto);

        // 공연 출처 저장
        saveSource(concert, dto);

        // 예매 정보 저장
        saveTicketSales(concert, dto);

        // 신규 예정 공연 알림 예약
        if (notifyNewConcert && isUpcomingConcert(concert)) {

            queueNotification(

                    Kind.NEW_CONCERT,

                    concert.getConcertId(),

                    null
            );
        }

        log.info("공연 저장 완료: id={}, title={}",
                concert.getConcertId(), concert.getName());

        return new SaveResult(concert.getConcertId(), true);
    }

    // 기존 공연 기본 정보 갱신
    private Integer updateConcert(
            ConcertSource source,
            ConcertCollectionDto dto
    ) {

        Concert concert = concertRepository.findByIdForUpdate(source.getConcert().getConcertId())
                .orElseThrow();

        // 변경 전 공연 일정 보관
        LocalDate previousStart = concert.getPeriodStart();

        LocalDate previousEnd = concert.getPeriodEnd();

        List<String> protectedFields = concert.getProtectedFields();

        // 공연명 갱신
        if (!protectedFields.contains("name")) {
            concert.setName(dto.title());
        }

        // 공연장 갱신
        if (!protectedFields.contains("venue_name")
                && dto.venueName() != null
                && !dto.venueName().isBlank()) {

            concert.setVenueName(dto.venueName());
        }

        // 이미지 갱신
        if (!protectedFields.contains("image_url")
                && dto.imageUrl() != null
                && !dto.imageUrl().isBlank()) {

            concert.setImageUrl(dto.imageUrl());
        }

        boolean sameNotice = hasText(dto.externalNoticeId())
                && Objects.equals(source.getExternalNoticeId(), dto.externalNoticeId());

        boolean sessionChanged = false;
        if (!isClosed(concert.getStatus())) {
            sessionChanged = updateSessions(concert, dto, sameNotice);
            updateTicketSales(concert, dto, sameNotice);
        }

        boolean scheduleChanged = sessionChanged
                || !Objects.equals(previousStart, concert.getPeriodStart())
                || !Objects.equals(previousEnd, concert.getPeriodEnd());

        // 실제 일정 변경 시에만 알림 예약
                if (scheduleChanged
                        && isUpcomingConcert(concert)) {

                    queueNotification(

                            Kind.CONCERT_CHANGED,

                            concert.getConcertId(),

                            null
                    );
                }

        if (!hasText(source.getExternalNoticeId()) && hasText(dto.externalNoticeId())) {
            source.setExternalNoticeId(dto.externalNoticeId());
        }
        if (!hasText(source.getExternalProductId()) && hasText(dto.externalProductId())) {
            source.setExternalProductId(dto.externalProductId());
        }

        // 공연 출처 URL 갱신
        source.setOriginalUrl(dto.originalUrl());

        // 마지막 수집 시간 갱신
        source.setLastCollectedAt(
                LocalDateTime.now(
                        ZoneId.of("Asia/Seoul")
                )
        );


        concertRepository.save(concert);
        sourceRepository.save(source);

        log.info("기존 공연 갱신 처리: id={}, title={}",
                concert.getConcertId(),
                concert.getName());

        return concert.getConcertId();
    }

    // 필수 수집 정보 검증
    private void validate(ConcertCollectionDto dto) {

        if (dto.title() == null || dto.title().isBlank()) {
            throw new IllegalArgumentException(
                    "공연 제목이 없습니다."
            );
        }

        if (dto.sourceName() == null
                || dto.sourceName().isBlank()
                || dto.originalUrl() == null
                || dto.originalUrl().isBlank()) {

            throw new IllegalArgumentException(
                    "공연 출처 정보가 없습니다."
            );
        }

        if ((dto.externalNoticeId() == null
                || dto.externalNoticeId().isBlank())
                && (dto.externalProductId() == null
                || dto.externalProductId().isBlank())) {

            throw new IllegalArgumentException(
                    "외부 공연 식별자가 없습니다."
            );
        }
    }

    // 기존 공연 출처 확인
    private ConcertSource findExistingSource(
            ConcertCollectionDto dto
    ) {

        List<ConcertSource> matches = new java.util.ArrayList<>();

        if (dto.externalProductId() != null
                && !dto.externalProductId().isBlank()) {

            matches.addAll(
                    sourceRepository
                            .findBySourceNameAndExternalProductId(
                                    dto.sourceName(),
                                    dto.externalProductId()
                            )
            );
        }

        if (dto.externalNoticeId() != null
                && !dto.externalNoticeId().isBlank()) {

            matches.addAll(
                    sourceRepository
                            .findBySourceNameAndExternalNoticeId(
                                    dto.sourceName(),
                                    dto.externalNoticeId()
                            )
            );
        }

        matches = matches.stream().distinct().toList();

        if (matches.size() > 1) {
            throw new IllegalStateException(
                    "공연 출처 중복 확인이 필요합니다."
            );
        }

        return matches.isEmpty() ? null : matches.get(0);
    }

    // 공연 기본 정보 저장
    private Concert saveConcert(ConcertCollectionDto dto) {

        Concert concert = new Concert();

        concert.setName(dto.title());
        concert.setVenueName(dto.venueName());
        concert.setImageUrl(dto.imageUrl());
        concert.setStatus("UNKNOWN");

        concert.setPeriodStart(collectionPeriodStart(dto));
        concert.setPeriodEnd(collectionPeriodEnd(dto));

        return concertRepository.save(concert);
    }

    private LocalDate collectionPeriodStart(ConcertCollectionDto dto) {
        return dto.periodStart() != null ? dto.periodStart() : dto.sessions().stream()
                .map(ConcertSessionDto::concertDate)
                .min(LocalDate::compareTo)
                .orElse(null);
    }

    private LocalDate collectionPeriodEnd(ConcertCollectionDto dto) {
        return dto.periodEnd() != null ? dto.periodEnd() : dto.sessions().stream()
                .map(ConcertSessionDto::concertDate)
                .max(LocalDate::compareTo)
                .orElse(null);
    }

    // 출연 아티스트 저장
    private void saveArtists(
            Concert concert,
            ConcertCollectionDto dto
    ) {

        for (String artistName : dto.artists().stream()
                .filter(name ->
                        name != null && !name.isBlank()
                )
                .map(String::trim)
                .distinct()
                .toList()) {


            // 아티스트 MBID 매칭
            String artistId =
                    artistMatchingService
                            .findArtistId(artistName)
                            .orElse(null);


            ConcertArtist artist = new ConcertArtist();

            artist.setConcert(concert);

            artist.setArtistName(artistName);

            artist.setArtistId(artistId);

            artist.setLinkStatus(
                    artistId == null
                            ? "UNLINKED"
                            : "LINKED"
            );


            artistRepository.save(artist);
        }
    }

    // 공연 회차 저장
    private void saveSessions(
            Concert concert,
            ConcertCollectionDto dto
    ) {

        for (ConcertSessionDto sessionDto
                : dto.sessions().stream().distinct().toList()) {

            ConcertSession session = new ConcertSession();

            session.setConcert(concert);
            session.setConcertDate(sessionDto.concertDate());
            session.setStartTime(sessionDto.startTime());
            session.setVenueName(dto.venueName());

            // 국내 예매처에서 수집한 공연
            // 국내 예매처에서 수집한 공연
            if ("MELON".equals(dto.sourceName())
                    || "TICKETLINK".equals(dto.sourceName())
                    || "NOL".equals(dto.sourceName())
                    || "YES24".equals(dto.sourceName())) {
                session.setCountry("KR");
            }

            session.setStatus("UNKNOWN");

            sessionRepository.save(session);
        }
    }

    // 공연 출처 저장
    private void saveSource(
            Concert concert,
            ConcertCollectionDto dto
    ) {

        LocalDateTime now = LocalDateTime.now(
                ZoneId.of("Asia/Seoul")
        );

        ConcertSource source = new ConcertSource();

        source.setConcert(concert);
        source.setSourceName(dto.sourceName());
        source.setExternalNoticeId(dto.externalNoticeId());
        source.setExternalProductId(dto.externalProductId());
        source.setOriginalUrl(dto.originalUrl());
        source.setFirstCollectedAt(now);
        source.setLastCollectedAt(now);

        sourceRepository.save(source);
    }

    // 예매 일정 및 가격 저장
    private void saveTicketSales(
            Concert concert,
            ConcertCollectionDto dto
    ) {

        for (TicketScheduleDto schedule
                : dto.ticketSchedules().stream()
                .distinct().toList()) {

            TicketSale ticketSale = new TicketSale();

            ticketSale.setConcert(concert);
            ticketSale.setSaleType(schedule.saleType());
            ticketSale.setStartAt(schedule.startAt());
            ticketSale.setEndAt(schedule.endAt());
            ticketSale.setSaleUrl(schedule.saleUrl());
            ticketSale.setConditions(schedule.conditions());
            ticketSale.setVendor(dto.sourceName());
            ticketSale.setExternalScheduleId(schedule.externalScheduleId());
            ticketSale.setStatus("UNKNOWN");
            ticketSale.setPrices(dto.seatPrices());

            ticketSaleRepository.save(ticketSale);
        }
    }

    // 식별 가능한 기존 회차만 변경하고 회차 ID를 유지한다.
    private boolean updateSessions(
            Concert concert, ConcertCollectionDto dto, boolean sameNotice
    ) {
        List<ConcertSession> existing = sessionRepository
                .findByConcert_ConcertId(concert.getConcertId());
        List<ConcertSessionDto> incoming = dto.sessions().stream().distinct().toList();
        boolean changed = false;

        if (existing.isEmpty() && !incoming.isEmpty()) {
            saveSessions(concert, dto);
            existing = sessionRepository.findByConcert_ConcertId(concert.getConcertId());
            changed = !existing.isEmpty();
        } else if (sameNotice && existing.size() == 1 && incoming.size() == 1) {
            changed = updateSingleSession(existing.get(0), incoming.get(0));
        }

        if (!existing.isEmpty()) {
            var protectedFields = concert.getProtectedFields();

            if (!protectedFields.contains("period_start")) {
                concert.setPeriodStart(existing.stream()
                        .map(ConcertSession::getConcertDate)
                        .min(LocalDate::compareTo)
                        .orElseThrow());
            }

            if (!protectedFields.contains("period_end")) {
                concert.setPeriodEnd(existing.stream()
                        .map(ConcertSession::getConcertDate)
                        .max(LocalDate::compareTo)
                        .orElseThrow());
            }
        }

        return changed;
    }

    private boolean updateSingleSession(ConcertSession session, ConcertSessionDto incoming) {
        if (incoming.concertDate() == null || isClosed(session.getStatus())) {
            return false;
        }

        var oldDate = session.getConcertDate();
        var oldTime = session.getStartTime();
        var newDate = incoming.concertDate();
        var newTime = incoming.startTime() == null ? oldTime : incoming.startTime();

        var current = now();
        if (oldDate.isBefore(current.toLocalDate())
                || oldDate.equals(current.toLocalDate()) && oldTime != null
                && oldTime.isBefore(current.toLocalTime())) {
            return false;
        }

        boolean dateChanged = !Objects.equals(oldDate, newDate);
        boolean timeChanged = !Objects.equals(oldTime, newTime);
        var locked = session.getProtectedFields();

        if ((dateChanged && locked.contains("concert_date"))
                || (timeChanged && locked.contains("start_time"))
                || (!dateChanged && !timeChanged)) {
            return false;
        }

        if (session.getEndAt() != null
                && (dateChanged || newTime != null
                && newDate.atTime(newTime).isAfter(session.getEndAt()))) {
            return false;
        }

        session.setConcertDate(newDate);
        session.setStartTime(newTime);
        sessionRepository.save(session);
        return true;
    }

    private void updateTicketSales(
            Concert concert, ConcertCollectionDto dto, boolean sameNotice
    ) {
        List<TicketSale> existing = ticketSaleRepository
                .findByConcert_ConcertId(concert.getConcertId()).stream()
                .filter(ticket -> Objects.equals(ticket.getVendor(), dto.sourceName()))
                .toList();

        List<TicketScheduleDto> incoming = dto.ticketSchedules().stream().distinct().toList();
        Set<Integer> usedTicketIds = new HashSet<>();
        Set<TicketScheduleDto> matched = new HashSet<>();

        // 원본 ID가 이미 연결된 예매를 먼저 처리한다.
        for (TicketScheduleDto schedule : incoming) {
            String externalId = schedule.externalScheduleId();
            if (!hasText(externalId) || incoming.stream()
                    .filter(item -> externalId.equals(item.externalScheduleId())).count() != 1) {
                continue;
            }

            var matches = existing.stream()
                    .filter(ticket -> externalId.equals(ticket.getExternalScheduleId()))
                    .toList();

            if (matches.size() == 1 && usedTicketIds.add(matches.get(0).getTicketSaleId())) {
                applyTicketUpdate(concert, matches.get(0), schedule, dto.seatPrices());
                matched.add(schedule);
            }
        }

        if (!sameNotice) {
            return;
        }

        for (TicketScheduleDto schedule : incoming) {
            if (matched.contains(schedule)) continue;

            if (hasText(schedule.externalScheduleId()) && incoming.stream()
                    .filter(item -> schedule.externalScheduleId().equals(item.externalScheduleId()))
                    .count() != 1) {
                continue;
            }

            var sameType = existing.stream()
                    .filter(ticket -> saleTypeKey(ticket.getSaleType())
                            .equals(saleTypeKey(schedule.saleType())))
                    .toList();

            var unassigned = sameType.stream()
                    .filter(ticket -> !usedTicketIds.contains(ticket.getTicketSaleId())
                            && !hasText(ticket.getExternalScheduleId()))
                    .toList();

            var exact = unassigned.stream()
                    .filter(ticket -> Objects.equals(ticket.getStartAt(), schedule.startAt()))
                    .toList();

            TicketSale ticket = null;

            if (exact.size() == 1 && incoming.stream()
                    .filter(item -> saleTypeKey(item.saleType()).equals(saleTypeKey(schedule.saleType()))
                            && Objects.equals(item.startAt(), schedule.startAt()))
                    .count() == 1) {
                ticket = exact.get(0);
            } else if (exact.isEmpty() && sameType.size() == 1 && unassigned.size() == 1
                    && unassigned.get(0).getSession() == null
                    && incoming.stream()
                    .filter(item -> saleTypeKey(item.saleType()).equals(saleTypeKey(schedule.saleType())))
                    .count() == 1) {
                // 같은 공지와 예매 유형 안에서 후보가 하나인 경우만 연결한다.
                ticket = unassigned.get(0);
            }

            if (ticket != null) {
                usedTicketIds.add(ticket.getTicketSaleId());
                applyTicketUpdate(concert, ticket, schedule, dto.seatPrices());
            }
        }
    }

    private void applyTicketUpdate(
            Concert concert, TicketSale ticket, TicketScheduleDto schedule, List<SeatPriceDto> prices
    ) {
        if (isClosed(ticket.getStatus())) return;

        var locked = ticket.getProtectedFields();
        var previousStart = ticket.getStartAt();
        var previousEnd = ticket.getEndAt();

        var nextStart = !locked.contains("start_at") && schedule.startAt() != null
                ? schedule.startAt() : previousStart;
        var nextEnd = !locked.contains("end_at") && schedule.endAt() != null
                ? schedule.endAt() : previousEnd;

        if (nextStart != null && nextEnd != null && nextEnd.isBefore(nextStart)) {
            log.warn("예매 시작·종료 시간이 맞지 않아 유지: ticketSaleId={}", ticket.getTicketSaleId());
            return;
        }

        if (!hasText(ticket.getExternalScheduleId()) && hasText(schedule.externalScheduleId())) {
            ticket.setExternalScheduleId(schedule.externalScheduleId());
        }
        if (!locked.contains("prices") && !prices.isEmpty()) {
            ticket.setPrices(prices);
        }
        if (!locked.contains("sale_url") && hasText(schedule.saleUrl())) {
            ticket.setSaleUrl(schedule.saleUrl());
        }

        ticket.setStartAt(nextStart);
        ticket.setEndAt(nextEnd);
        ticketSaleRepository.save(ticket);

        boolean changed = !Objects.equals(previousStart, nextStart)
                || !Objects.equals(previousEnd, nextEnd);

        if (changed && isUpcomingConcert(concert)) {
            queueNotification(
                    Kind.TICKET_CHANGED, concert.getConcertId(), ticket.getTicketSaleId()
            );
        }
    }

    private static boolean hasText(String value) {
        return value != null && !value.isBlank();
    }

    private static String saleTypeKey(String value) {
        return value == null ? "" : value.replaceAll("\\s+", "").toLowerCase(Locale.ROOT);
    }

    private static boolean isClosed(String status) {
        return "CANCELED".equals(status) || "CANCELLED".equals(status)
                || "POSTPONED".equals(status) || "ENDED".equals(status);
    }

    // 현재 한국 시간
    private LocalDateTime now() {

        return LocalDateTime.now(
                ZoneId.of("Asia/Seoul")
        );
    }

    // 알림 대상 공연 확인
    private boolean isUpcomingConcert(
            Concert concert
    ) {

        String status = concert.getStatus();

        if ("CANCELED".equals(status)
                || "CANCELLED".equals(status)
                || "POSTPONED".equals(status)
                || "ENDED".equals(status)) {

            return false;
        }

        LocalDate today = now().toLocalDate();

        LocalDate endDate =
                concert.getPeriodEnd() != null
                        ? concert.getPeriodEnd()
                        : concert.getPeriodStart();

        return endDate != null
                && !endDate.isBefore(today);
    }

    // 공연 관련 알림 이벤트 예약
    private void queueNotification(

            Kind kind,

            Integer concertId,

            Integer ticketSaleId

    ) {

        String eventKey;

        if (kind == Kind.NEW_CONCERT) {

            // 신규 공연 알림은 공연당 한 번만 생성
            eventKey = "new-concert:" + concertId;

        } else {

            // 실제 데이터 변경마다 별도 이벤트 생성
            eventKey =
                    kind.name()
                            + ":"
                            + UUID.randomUUID();
        }


        notificationService.queueConcertEvent(

                eventKey,

                kind,

                concertId,

                ticketSaleId,

                now()
        );
    }
}