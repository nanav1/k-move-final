package com.jpoparchive.back.notification.entity;

import jakarta.persistence.*;

import lombok.Getter;
import lombok.AccessLevel;
import lombok.NoArgsConstructor;

import java.time.LocalDateTime;

@Entity
@Table(
        name = "notification_events",
        indexes = @Index(
                name = "idx_notification_events_due",
                columnList = "processed,due_at"
        )
)
@Getter
@NoArgsConstructor(access = AccessLevel.PROTECTED)
public class PendingNotificationEvent {

    // 이벤트 고유 식별자
    @Id
    @Column(name = "event_key", length = 100)
    private String eventKey;

    public enum Kind {

        NEW_CONCERT,

        CONCERT_CHANGED,

        CONCERT_CANCELLED,

        TICKET_CHANGED,

        TICKET_CANCELLED
    }

    @Enumerated(EnumType.STRING)
    @Column(name = "event_type",
            nullable = false, length = 30)
    private Kind eventType;

    @Column(name = "concert_id", nullable = false)
    private Integer concertId;

    @Column(name = "ticket_sale_id")
    private Integer ticketSaleId;

    // 실제 알림 생성 예정 시간
    @Column(name = "due_at", nullable = false)
    private LocalDateTime dueAt;

    @Column(nullable = false)
    private boolean processed;


    public PendingNotificationEvent(
            String eventKey,
            Kind eventType,
            Integer concertId,
            Integer ticketSaleId,
            LocalDateTime dueAt
    ) {

        this.eventKey = eventKey;
        this.eventType = eventType;
        this.concertId = concertId;
        this.ticketSaleId = ticketSaleId;
        this.dueAt = dueAt;
        this.processed = false;
    }

    public void markProcessed() {

        this.processed = true;
    }
}