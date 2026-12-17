package com.jpoparchive.back.notification.entity;

import com.jpoparchive.back.member.entity.Member;
import jakarta.persistence.*;

import lombok.Getter;
import lombok.AccessLevel;
import lombok.NoArgsConstructor;

import org.hibernate.annotations.OnDelete;
import org.hibernate.annotations.OnDeleteAction;

import java.time.LocalDateTime;
import java.time.ZoneId;

@Entity
@Table(
        name = "notifications",
        uniqueConstraints = @UniqueConstraint(
                name = "uq_notifications_member_id_dedupe_key",
                columnNames = {"member_id", "dedupe_key"}
        )
)
@Getter
@NoArgsConstructor(access = AccessLevel.PROTECTED)
public class Notification {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    @Column(name = "notification_id")
    private Integer notificationId;

    // 알림을 받는 회원
    @ManyToOne(fetch = FetchType.LAZY)
    @JoinColumn(name = "member_id", nullable = false)
    @OnDelete(action = OnDeleteAction.CASCADE)
    private Member member;

    // 알림 종류
    @Column(name = "notification_type",
            nullable = false, length = 30)
    private String notificationType;

    // 알림 내용
    @Column(nullable = false, columnDefinition = "TEXT")
    private String content;

    // 관련 공연 번호
    @Column(name = "concert_id")
    private Integer concertId;

    // 관련 예매 번호
    @Column(name = "ticket_sale_id")
    private Integer ticketSaleId;

    // 관련 게시글 번호
    @Column(name = "review_id")
    private Integer reviewId;

    // 중복 알림 방지용 키
    @Column(name = "dedupe_key",
            nullable = false, length = 255)
    private String dedupeKey;

    // 읽음 여부
    @Column(name = "is_read", nullable = false)
    private boolean readFlag;

    @Column(name = "created_at", nullable = false)
    private LocalDateTime createdAt;


    public Notification(
            Member member,
            String notificationType,
            String content,
            Integer concertId,
            Integer ticketSaleId,
            Integer reviewId,
            String dedupeKey
    ) {

        this.member = member;
        this.notificationType = notificationType;
        this.content = content;
        this.concertId = concertId;
        this.ticketSaleId = ticketSaleId;
        this.reviewId = reviewId;
        this.dedupeKey = dedupeKey;

        this.readFlag = false;

        this.createdAt = LocalDateTime.now(
                ZoneId.of("Asia/Seoul")
        );
    }

    // 알림 읽음 처리
    public void markAsRead() {

        this.readFlag = true;
    }
}