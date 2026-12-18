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

    @Transactional
    public Integer save(ConcertCollectionDto dto) {

        validate(dto);

        // 동일 출처의 기존 공연 확인
        ConcertSource existingSource = findExistingSource(dto);

        if (existingSource != null) {

            return updateConcert(existingSource, dto);
        }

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
        if (isUpcomingConcert(concert)) {

            queueNotification(

                    Kind.NEW_CONCERT,

                    concert.getConcertId(),

                    null
            );
        }

        log.info("공연 저장 완료: id={}, title={}",
                concert.getConcertId(), concert.getName());

        return concert.getConcertId();
    }

    // 기존 공연 기본 정보 갱신
    private Integer updateConcert(
            ConcertSource source,
            ConcertCollectionDto dto
    ) {

        Concert concert = source.getConcert();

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

        // 누락된 공연 회차 추가
        updateSessions(concert, dto);

        // 기존 예매 정보 보완
        updateTicketSales(concert, dto);

        // 공연 일정 변경 여부 확인
        boolean scheduleChanged =

                !Objects.equals(
                        previousStart,
                        concert.getPeriodStart()
                )

                        || !Objects.equals(
                        previousEnd,
                        concert.getPeriodEnd()
                );


        // 실제 일정 변경 시에만 알림 예약
                if (scheduleChanged
                        && isUpcomingConcert(concert)) {

                    queueNotification(

                            Kind.CONCERT_CHANGED,

                            concert.getConcertId(),

                            null
                    );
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

        LocalDate periodStart = dto.sessions().stream()
                .map(ConcertSessionDto::concertDate)
                .min(LocalDate::compareTo)
                .orElse(null);

        LocalDate periodEnd = dto.sessions().stream()
                .map(ConcertSessionDto::concertDate)
                .max(LocalDate::compareTo)
                .orElse(null);

        concert.setPeriodStart(periodStart);
        concert.setPeriodEnd(periodEnd);

        return concertRepository.save(concert);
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
            if ("MELON".equals(dto.sourceName())
                    || "TICKETLINK".equals(dto.sourceName())
                    || "NOL".equals(dto.sourceName())) {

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
            ticketSale.setStatus("UNKNOWN");
            ticketSale.setPrices(dto.seatPrices());

            ticketSaleRepository.save(ticketSale);
        }
    }

    // 누락된 공연 회차 추가 및 공연 기간 보완
    private void updateSessions(
            Concert concert,
            ConcertCollectionDto dto
    ) {

        List<ConcertSession> existingSessions =
                sessionRepository.findByConcert_ConcertId(
                        concert.getConcertId()
                );

        // 기존 회차가 없는 공연만 신규 회차 추가
        if (existingSessions.isEmpty()
                && !dto.sessions().isEmpty()) {

            saveSessions(concert, dto);

            existingSessions =
                    sessionRepository.findByConcert_ConcertId(
                            concert.getConcertId()
                    );
        }

        if (existingSessions.isEmpty()) {
            return;
        }

        LocalDate periodStart = existingSessions.stream()
                .map(ConcertSession::getConcertDate)
                .min(LocalDate::compareTo)
                .orElse(null);

        LocalDate periodEnd = existingSessions.stream()
                .map(ConcertSession::getConcertDate)
                .max(LocalDate::compareTo)
                .orElse(null);

        List<String> protectedFields =
                concert.getProtectedFields();

        if (!protectedFields.contains("period_start")) {
            concert.setPeriodStart(periodStart);
        }

        if (!protectedFields.contains("period_end")) {
            concert.setPeriodEnd(periodEnd);
        }
    }

    // 기존 예매 정보 보완
    private void updateTicketSales(
            Concert concert,
            ConcertCollectionDto dto
    ) {

        List<TicketSale> existingSales =
                ticketSaleRepository.findByConcert_ConcertId(
                        concert.getConcertId()
                );

        for (TicketScheduleDto schedule
                : dto.ticketSchedules().stream()
                .distinct().toList()) {

            List<TicketSale> matches = existingSales.stream()
                    .filter(sale ->
                            Objects.equals(
                                    sale.getVendor(),
                                    dto.sourceName()
                            )
                                    && Objects.equals(
                                    sale.getSaleType(),
                                    schedule.saleType()
                            )
                                    && Objects.equals(
                                    sale.getStartAt(),
                                    schedule.startAt()
                            )
                    )
                    .toList();

            if (matches.size() != 1) {
                continue;
            }

            TicketSale sale = matches.get(0);

            // 변경 전 예매 일정 보관
            LocalDateTime previousStart =
                    sale.getStartAt();

            LocalDateTime previousEnd =
                    sale.getEndAt();

            List<String> protectedFields =
                    sale.getProtectedFields();

            // 좌석 가격 갱신
            if (!protectedFields.contains("prices")
                    && !dto.seatPrices().isEmpty()) {

                sale.setPrices(dto.seatPrices());
            }

            // 예매 URL 갱신
            if (!protectedFields.contains("sale_url")
                    && schedule.saleUrl() != null
                    && !schedule.saleUrl().isBlank()) {

                sale.setSaleUrl(schedule.saleUrl());
            }

            // 예매 종료 시간 갱신
            if (!protectedFields.contains("end_at")
                    && schedule.endAt() != null) {

                sale.setEndAt(schedule.endAt());
            }

            ticketSaleRepository.save(sale);

            // 예매 일정 변경 여부
            boolean ticketScheduleChanged =

                    !Objects.equals(
                            previousStart,
                            sale.getStartAt()
                    )

                            || !Objects.equals(
                            previousEnd,
                            sale.getEndAt()
                    );


            // 실제 예매 일정 변경 시 알림 예약
            if (ticketScheduleChanged
                    && isUpcomingConcert(concert)) {

                queueNotification(

                        Kind.TICKET_CHANGED,

                        concert.getConcertId(),

                        sale.getTicketSaleId()
                );
            }
        }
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