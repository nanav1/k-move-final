package com.jpoparchive.back.notification.service;

import com.jpoparchive.back.common.exception.BusinessException;
import com.jpoparchive.back.common.exception.ErrorCode;

import com.jpoparchive.back.member.entity.Member;
import com.jpoparchive.back.member.entity.MemberStatus;
import com.jpoparchive.back.member.repository.MemberRepository;
import com.jpoparchive.back.member.security.MemberPrincipal;

import com.jpoparchive.back.notification.dto.NotificationResponse;
import com.jpoparchive.back.notification.entity.Notification;
import com.jpoparchive.back.notification.entity.PendingNotificationEvent;
import com.jpoparchive.back.notification.repository.NotificationRepository;
import com.jpoparchive.back.notification.repository.NotificationEventRepository;

import com.jpoparchive.back.review.repository.ReviewRepository;
import com.jpoparchive.back.review.repository.RelatedReviewRepository;
import com.jpoparchive.back.review.service.CommunityService.CommentCreated;

import lombok.RequiredArgsConstructor;

import org.springframework.context.event.EventListener;
import org.springframework.data.domain.PageRequest;
import org.springframework.data.domain.Slice;

import org.springframework.jdbc.core.JdbcTemplate;

import org.springframework.stereotype.Service;

import org.springframework.transaction.annotation.Transactional;
import org.springframework.transaction.annotation.Propagation;

import java.time.*;
import java.util.*;

@Service
@RequiredArgsConstructor
public class NotificationService {

    private final NotificationRepository notificationRepository;

    private final NotificationEventRepository eventRepository;

    private final MemberRepository memberRepository;

    private final ReviewRepository reviewRepository;

    private final RelatedReviewRepository relatedRepository;

    private final JdbcTemplate jdbc;


    private LocalDateTime now() {

        return LocalDateTime.now(
                ZoneId.of("Asia/Seoul")
        );
    }


    // 1. 알림 목록 조회
    @Transactional(readOnly = true)
    public NotificationResponse.ListResponse getNotifications(

            MemberPrincipal principal,

            int page,

            int size
    ) {

        Long memberId = requireMemberId(principal);

        if (page < 0 || size < 1 || size > 50) {

            throw new BusinessException(
                    ErrorCode.BAD_REQUEST
            );
        }

        Slice<Notification> notifications =
                notificationRepository
                        .findAllByMember_IdOrderByCreatedAtDescNotificationIdDesc(

                                memberId,

                                PageRequest.of(page, size)
                        );

        List<NotificationResponse> items =
                notifications.getContent()
                        .stream()
                        .map(this::toResponse)
                        .toList();

        return new NotificationResponse.ListResponse(

                items,

                notificationRepository
                        .countByMember_IdAndReadFlagFalse(
                                memberId
                        ),

                notifications.hasNext()
        );
    }


    // 2. 읽지 않은 알림 개수 조회
    @Transactional(readOnly = true)
    public long getUnreadCount(
            MemberPrincipal principal
    ) {

        return notificationRepository
                .countByMember_IdAndReadFlagFalse(
                        requireMemberId(principal)
                );
    }


    // 3. 특정 알림 읽음 처리
    @Transactional
    public NotificationResponse markRead(

            MemberPrincipal principal,

            Integer notificationId
    ) {

        Long memberId = requireMemberId(principal);

        Notification notification =
                notificationRepository
                        .findByNotificationIdAndMember_Id(

                                notificationId,

                                memberId
                        )
                        .orElseThrow(() ->
                                new BusinessException(
                                        ErrorCode.NOT_FOUND
                                )
                        );

        notification.markAsRead();

        return toResponse(notification);
    }


    // 4. 모든 알림 읽음 처리
    @Transactional
    public int markAllRead(
            MemberPrincipal principal
    ) {

        return notificationRepository.markAllAsRead(
                requireMemberId(principal)
        );
    }


    // 5. 댓글 작성 이벤트 감지
    @EventListener
    @Transactional(propagation = Propagation.MANDATORY)
    public void handleCommentCreated(
            CommentCreated event
    ) {

        // 자신의 게시글에 작성한 댓글은 제외
        if (Objects.equals(
                event.receiverId(),
                event.writerId()
        )) {
            return;
        }

        Member receiver = memberRepository

                .findById(event.receiverId())

                .orElse(null);

        if (receiver == null
                || receiver.getStatus()
                != MemberStatus.ACTIVE
                || !receiver.isEmailVerified()) {

            return;
        }

        String key = "comment:" + event.commentId();

        String content =
                event.writerNickname()
                        + "님이 회원님의 기록에 댓글을 작성했습니다.";

        saveNotification(

                receiver,

                "COMMENT",

                content,

                null,

                null,

                event.reviewId(),

                key
        );
    }


    // 6. 신규 공연 및 변경 이벤트 예약
    // 공연 수집 담당 코드에서 호출할 메서드
    @Transactional(propagation = Propagation.MANDATORY)
    public void queueConcertEvent(

            String eventKey,

            PendingNotificationEvent.Kind kind,

            Integer concertId,

            Integer ticketSaleId,

            LocalDateTime reflectedAt
    ) {

        if (eventKey == null
                || eventKey.isBlank()
                || eventKey.length() > 100
                || kind == null
                || concertId == null
                || concertId <= 0
                || reflectedAt == null) {

            throw new BusinessException(
                    ErrorCode.BAD_REQUEST
            );
        }

        boolean ticketEvent =
                kind == PendingNotificationEvent.Kind.TICKET_CHANGED
                        || kind == PendingNotificationEvent.Kind.TICKET_CANCELLED;

        if (ticketEvent != (ticketSaleId != null)) {

            throw new BusinessException(
                    ErrorCode.BAD_REQUEST
            );
        }

        // 동일한 수집 이벤트는 한 번만 예약
        PendingNotificationEvent existing =
                eventRepository.findById(eventKey)
                        .orElse(null);

        if (existing != null) {

            if (existing.getEventType() != kind
                    || !Objects.equals(
                    existing.getConcertId(), concertId)
                    || !Objects.equals(
                    existing.getTicketSaleId(), ticketSaleId)) {

                throw new BusinessException(
                        ErrorCode.CONFLICT
                );
            }

            return;
        }

        // 등록 또는 변경 이후 도래하는 오전 10시
        LocalDateTime dueAt =
                reflectedAt.toLocalDate()
                        .atTime(10, 0);

        if (!dueAt.isAfter(reflectedAt)) {

            dueAt = dueAt.plusDays(1);
        }

        eventRepository.save(

                new PendingNotificationEvent(

                        eventKey,

                        kind,

                        concertId,

                        ticketSaleId,

                        dueAt
                )
        );
    }


    // 7. 실행 예정 시간이 지난 이벤트 조회
    @Transactional(readOnly = true)
    public List<String> getDueEventKeys() {

        return eventRepository.findDueKeys(

                now(),

                PageRequest.of(0, 100)
        );
    }


    // 8. 예약된 공연 알림 생성
    @Transactional
    public void processConcertEvent(String eventKey) {

        if (!ready(
                "concerts",
                "concert_artists",
                "favorites"
        )) {
            return;
        }

        PendingNotificationEvent event =
                eventRepository
                        .findOneByEventKey(eventKey)
                        .orElse(null);

        if (event == null
                || event.isProcessed()
                || event.getDueAt().isAfter(now())) {

            return;
        }

        String concertTitle =
                findConcertTitle(event.getConcertId());

        if (concertTitle == null) {

            event.markProcessed();
            return;
        }

        String content = switch (
                event.getEventType()
                ) {

            case NEW_CONCERT ->
                    concertTitle + " 신규 공연이 등록되었습니다.";

            case CONCERT_CHANGED ->
                    concertTitle + " 공연 일정이 변경되었습니다.";

            case CONCERT_CANCELLED ->
                    concertTitle + " 공연이 취소되었습니다.";

            case TICKET_CHANGED ->
                    concertTitle + " 예매 일정이 변경되었습니다.";

            case TICKET_CANCELLED ->
                    concertTitle + " 예매 일정이 취소되었습니다.";
        };

        String type =
                event.getTicketSaleId() == null
                        ? "CONCERT"
                        : "TICKET";

        sendToFavoriteMembers(

                event.getConcertId(),

                event.getTicketSaleId(),

                type,

                content,

                "event:" + eventKey
        );

        event.markProcessed();
    }


    // 예매 일정 데이터
    private record Ticket(

            Integer ticketSaleId,

            Integer concertId,

            String title,

            LocalDateTime startAt

    ) {}


    // 9. 예매 시작 24시간 전 및 1시간 전 알림
    @Transactional
    public void processTicketReminders() {

        if (!ready(

                "ticket_sales",

                "concerts",

                "concert_sessions",

                "concert_artists",

                "favorites"
        )) {

            return;
        }

        LocalDateTime currentTime = now();

        List<Ticket> tickets = jdbc.query("""
            SELECT
                ts.ticket_sale_id,
                ts.concert_id,
                c.name,
                ts.start_at
            FROM ticket_sales ts
            JOIN concerts c
                ON c.concert_id = ts.concert_id
            LEFT JOIN concert_sessions cs
                ON cs.session_id = ts.session_id
                AND cs.concert_id = c.concert_id
            WHERE ts.start_at > ?
              AND ts.start_at <= ?
              AND ts.status NOT IN (
                  'CANCELLED', 'CANCELED',
                  'POSTPONED', 'COMPLETED', 'ENDED'
              )
              AND c.status NOT IN (
                  'CANCELLED', 'CANCELED',
                  'POSTPONED', 'COMPLETED', 'ENDED'
              )
              AND (
                  ts.session_id IS NULL
                  OR cs.status NOT IN (
                      'CANCELLED', 'CANCELED',
                      'POSTPONED', 'COMPLETED', 'ENDED'
                  )
              )
            ORDER BY ts.start_at, ts.ticket_sale_id
            """,

                (rs, n) -> new Ticket(

                        rs.getInt("ticket_sale_id"),

                        rs.getInt("concert_id"),

                        Objects.toString(
                                rs.getString("name"), "관심 공연"
                        ),

                        rs.getObject(
                                "start_at",
                                LocalDateTime.class
                        )
                ),

                currentTime,

                currentTime.plusHours(24)
        );


        for (Ticket ticket : tickets) {

            boolean withinOneHour =
                    !ticket.startAt().isAfter(
                            currentTime.plusHours(1)
                    );

            int hours = withinOneHour ? 1 : 24;

            String content = withinOneHour

                    ? ticket.title()
                    + " 예매가 1시간 이내에 시작됩니다."

                    : ticket.title()
                    + " 예매가 24시간 이내에 시작됩니다.";

            // 시작 일시가 변경되면 새 일정 기준으로 처리
            String key =

                    "ticket:"
                            + ticket.ticketSaleId()
                            + ":"
                            + ticket.startAt()
                            + ":"
                            + hours;

            sendToFavoriteMembers(

                    ticket.concertId(),

                    ticket.ticketSaleId(),

                    "TICKET",

                    content,

                    key
            );
        }
    }


    // 10. 알림을 허용한 즐겨찾기 회원 조회
    private void sendToFavoriteMembers(

            Integer concertId,

            Integer ticketSaleId,

            String type,

            String content,

            String key
    ) {

        List<Long> memberIds = jdbc.query("""
            SELECT DISTINCT m.id
            FROM members m
            JOIN favorites f
                ON f.member_id = m.id
            JOIN concert_artists ca
                ON ca.artist_id = f.artist_id
            WHERE ca.concert_id = ?
              AND f.notify_enabled = TRUE
              AND m.status = 'ACTIVE'
              AND m.email_verified = TRUE
            ORDER BY m.id
            """,

                (rs, n) -> rs.getLong("id"),

                concertId
        );

        for (Long memberId : memberIds) {

            Member member =
                    memberRepository.findOneById(memberId)
                            .orElse(null);

            if (member == null
                    || member.getStatus()
                    != MemberStatus.ACTIVE
                    || !member.isEmailVerified()) {

                continue;
            }

            // 알림 생성 직전 설정 재확인
            Integer enabled = jdbc.queryForObject("""
                SELECT COUNT(*)
                FROM favorites f
                JOIN concert_artists ca
                    ON ca.artist_id = f.artist_id
                WHERE f.member_id = ?
                  AND ca.concert_id = ?
                  AND f.notify_enabled = TRUE
                """,

                    Integer.class,

                    memberId,

                    concertId
            );

            if (enabled == null || enabled == 0) {

                continue;
            }

            saveNotification(

                    member,

                    type,

                    content,

                    concertId,

                    ticketSaleId,

                    null,

                    key
            );
        }
    }


    // 11. 공통 알림 저장 및 중복 방지
    private void saveNotification(

            Member member,

            String type,

            String content,

            Integer concertId,

            Integer ticketSaleId,

            Integer reviewId,

            String key
    ) {

        boolean exists =
                notificationRepository
                        .existsByMember_IdAndDedupeKey(

                                member.getId(),

                                key
                        );

        if (exists) {
            return;
        }

        Notification notification =
                new Notification(

                        member,

                        type,

                        content,

                        concertId,

                        ticketSaleId,

                        reviewId,

                        key
                );

        notificationRepository.save(notification);
    }


    // 12. 프론트 응답 DTO 변환
    private NotificationResponse toResponse(
            Notification notification
    ) {

        String targetTitle = null;

        Integer reviewId =
                notification.getReviewId();

        Integer concertId =
                notification.getConcertId();

        Integer ticketSaleId =
                notification.getTicketSaleId();

        boolean available = false;


        // 댓글 알림의 게시글 확인
        if (reviewId != null) {

            var review = reviewRepository
                    .findById(reviewId)
                    .orElse(null);

            if (review != null
                    && (
                    review.isPublicVisible()
                            || Objects.equals(

                            review.getMember().getId(),

                            notification.getMember().getId()
                    )
            )) {

                targetTitle = review.getTitle();

                available = true;

            } else {

                reviewId = null;
            }

            // 공연 관련 알림
        } else if (concertId != null
                && ready("concerts")) {

            targetTitle =
                    findConcertTitle(concertId);

            available = targetTitle != null;

            if (!available) {

                concertId = null;
                ticketSaleId = null;
            }
        }

        return new NotificationResponse(

                notification.getNotificationId(),

                notification.getNotificationType(),

                notification.getContent(),

                targetTitle,

                concertId,

                ticketSaleId,

                reviewId,

                notification.isReadFlag(),

                available,

                notification.getCreatedAt()
        );
    }


    // 공연 제목 조회
    private String findConcertTitle(
            Integer concertId
    ) {

        List<String> titles = jdbc.query("""
            SELECT name
            FROM concerts
            WHERE concert_id = ?
            """,

                (rs, n) -> Objects.toString(
                        rs.getString("name"), "공연"
                ),

                concertId
        );

        return titles.isEmpty()
                ? null
                : titles.get(0);
    }


    // 현재 로그인 회원 식별
    private Long requireMemberId(
            MemberPrincipal principal
    ) {

        if (principal == null
                || principal.id() == null) {

            throw new BusinessException(
                    ErrorCode.UNAUTHORIZED
            );
        }

        return principal.id();
    }


    // 개발 환경의 DB 연결 상태 확인
    private boolean ready(String... tables) {

        for (String table : tables) {

            if (!relatedRepository.tableReady(table)) {

                return false;
            }
        }

        return true;
    }
}